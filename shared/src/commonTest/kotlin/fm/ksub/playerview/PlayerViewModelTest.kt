package fm.ksub.playerview

import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.queue_cleared
import fm.ksub.shared.generated.resources.undo
import fm.ksub.ui.common.UiText
import fm.ksub.decompose.player.PlayerComponent
import fm.ksub.domain.models.TrackItem
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.logging.LogLevel
import fm.ksub.logging.RecordingAppLogger
import fm.ksub.player.MediaPlayer
import fm.ksub.player.MediaPlayerListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Records calls and captures the listener handed to [prepare], so tests can drive
 * playback callbacks without a real player.
 */
private class FakeMediaPlayer : MediaPlayer {
    var capturedListener: MediaPlayerListener? = null
    var preparedTracks = mutableListOf<TrackItem>()
    var currentPositionMillis: Long? = null
    var durationMillis: Long? = null
    val seekTargets = mutableListOf<Long>()

    override fun prepare(mediaItem: TrackItem, listener: MediaPlayerListener) {
        capturedListener = listener
        preparedTracks.add(mediaItem)
    }

    override fun setTrackList(trackList: List<TrackItem>, currentTrackId: String) = Unit
    override fun playNextTrack(): Boolean = false
    override fun playPreviousTrack(): Boolean = false
    override fun playTrackAtIndex(index: Int): Boolean = false
    override fun start() = Unit
    override fun pause() = Unit
    override fun getCurrentPosition(): Long? = currentPositionMillis
    override fun getDuration(): Long? = durationMillis
    override fun seekTo(positionMillis: Long) { seekTargets.add(positionMillis) }
    override fun isPlaying(): Boolean = false
    override fun getCurrentTrack(): TrackItem? = null
}

private fun track(id: String, name: String = "Track $id") = TrackItem(
    id = id,
    name = name,
    artists = emptyList(),
    albumImageUrl = "",
    previewUrl = "",
    duration = "100",
    fileType = "mp3",
    album = "Album",
    publishDate = "2023"
)

private fun playerViewModel(
    mediaPlayer: FakeMediaPlayer,
    logger: RecordingAppLogger = RecordingAppLogger()
) = PlayerViewModel(
    mediaPlayerController = mediaPlayer,
    playQueueManager = PlayQueueManager(),
    trackList = listOf(track("1")),
    selectedTrack = "1",
    playerInputs = MutableSharedFlow<PlayerComponent.Input>(),
    logger = logger
)

/**
 * The exact string shape `MediaPlayerController.kt:133` builds and hands to
 * `MediaPlayerListener.onError`. `TrackItem.previewUrl` is the credentialed stream URL, so the
 * player's own error text embeds the user's password in `enc:` hex.
 */
private const val CREDENTIALED_PLAYER_ERROR =
    "Android playback error: Source error URL: " +
        "http://host/rest/stream.view?u=dan&p=enc:6d79736563726574&v=1.16.1 (Code: 2004)"

private const val PASSWORD_HEX = "6d79736563726574"

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testOnErrorRequestsSnackbar() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val playQueueManager = PlayQueueManager()

        val trackList = listOf(track("track1", "Test Track"))

        val viewModel = PlayerViewModel(
            mediaPlayerController = mediaPlayer,
            playQueueManager = playQueueManager,
            trackList = trackList,
            selectedTrack = "track1",
            playerInputs = MutableSharedFlow<PlayerComponent.Input>(),
            logger = RecordingAppLogger()
        )

        // The listener is captured during init -> playTrack -> prepare.
        val listener = assertNotNull(
            mediaPlayer.capturedListener,
            "prepare() should have been called during init"
        )
        listener.onError("Real playback error")

        advanceUntilIdle()

        val request = assertNotNull(
            viewModel.snackbarRequests.value,
            "A snackbar should have been requested for onError"
        )
        // Player error text is upstream, so it passes through — after credential redaction.
        // This message carries no URL, so redaction leaves it untouched.
        assertEquals(UiText.Raw("Real playback error"), request.message)
        assertTrue(request.withDismissAction, "Error snackbars should be dismissable")
    }

    @Test
    fun testPlayerErrorDoesNotLogCredentialsFromTheStreamUrl() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val logger = RecordingAppLogger()
        playerViewModel(mediaPlayer, logger)

        val listener = assertNotNull(
            mediaPlayer.capturedListener,
            "prepare() should have been called during init"
        )
        listener.onError(CREDENTIALED_PLAYER_ERROR)

        advanceUntilIdle()

        val logged = logger.entriesAt(LogLevel.ERROR).joinToString("\n") { it.message }
        assertFalse(
            logged.contains(PASSWORD_HEX),
            "A playback error must not write the stream URL's password to the log — the log file " +
                "is attached to support email"
        )
        assertTrue(logged.contains("p=REDACTED"), "The password parameter should be redacted, not dropped")
        assertTrue(logged.contains("2004"), "The player error code must survive redaction")
    }

    @Test
    fun testPlayerErrorSnackbarDoesNotShowCredentials() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val viewModel = playerViewModel(mediaPlayer)

        val listener = assertNotNull(
            mediaPlayer.capturedListener,
            "prepare() should have been called during init"
        )
        listener.onError(CREDENTIALED_PLAYER_ERROR)

        advanceUntilIdle()

        val request = assertNotNull(
            viewModel.snackbarRequests.value,
            "A snackbar should have been requested for onError"
        )
        val shown = (request.message as UiText.Raw).value
        assertFalse(
            shown.contains(PASSWORD_HEX),
            "The password must never be rendered in a snackbar the user can screenshot into a bug report"
        )
        assertTrue(shown.contains("p=REDACTED"), "The password parameter should be redacted, not dropped")
        assertTrue(shown.contains("2004"), "The player error code must survive redaction")
    }

    @Test
    fun testPlayerErrorStateDoesNotRetainCredentials() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val viewModel = playerViewModel(mediaPlayer)

        val listener = assertNotNull(
            mediaPlayer.capturedListener,
            "prepare() should have been called during init"
        )
        listener.onError(CREDENTIALED_PLAYER_ERROR)

        advanceUntilIdle()

        val retained = assertNotNull(
            viewModel.playerViewState.value.errorMessage,
            "onError should record the error on the player state"
        )
        assertFalse(
            retained.contains(PASSWORD_HEX),
            "playerViewState.errorMessage is a UI-bound field, so it must not hold the password"
        )
    }

    @Test
    fun testClearQueueRequestsUndoableSnackbar() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val playQueueManager = PlayQueueManager()

        val trackList = listOf(track("1"), track("2"))
        playQueueManager.setQueue(trackList, "1")

        val viewModel = PlayerViewModel(
            mediaPlayerController = mediaPlayer,
            playQueueManager = playQueueManager,
            trackList = trackList,
            selectedTrack = "1",
            playerInputs = MutableSharedFlow<PlayerComponent.Input>(),
            logger = RecordingAppLogger()
        )

        viewModel.clearQueue()
        advanceUntilIdle()

        val request = assertNotNull(viewModel.snackbarRequests.value)
        assertEquals(UiText.Resource(Res.string.queue_cleared), request.message)
        assertEquals(UiText.Resource(Res.string.undo), request.actionLabel)
        assertEquals(0, playQueueManager.queueState.value.tracks.size, "Queue should be cleared")

        // Taking the undo action restores the queue.
        assertNotNull(request.onAction).invoke()
        advanceUntilIdle()
        assertEquals(2, playQueueManager.queueState.value.tracks.size, "Undo should restore the queue")
    }

    @Test
    fun testPlayTrackAtIndexUpdatesIndex() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val playQueueManager = PlayQueueManager()

        val trackList = listOf(track("1"), track("2"), track("3"))
        playQueueManager.setQueue(trackList, "1")

        val viewModel = PlayerViewModel(
            mediaPlayerController = mediaPlayer,
            playQueueManager = playQueueManager,
            trackList = trackList,
            selectedTrack = "1",
            playerInputs = MutableSharedFlow<PlayerComponent.Input>(),
            logger = RecordingAppLogger()
        )

        assertEquals(0, playQueueManager.queueState.value.currentIndex, "Initial index should be 0")

        viewModel.playTrackAtIndex(2)
        advanceUntilIdle()

        assertEquals(2, playQueueManager.queueState.value.currentIndex, "Index should be updated to 2")
    }

    @Test
    fun testRewind5SecondsSeeksBackFiveThousandMillis() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val viewModel = playerViewModel(mediaPlayer)
        mediaPlayer.currentPositionMillis = 30_000L
        mediaPlayer.seekTargets.clear()

        viewModel.rewind5Seconds()
        advanceUntilIdle()

        assertEquals(
            listOf(25_000L),
            mediaPlayer.seekTargets,
            "Rewind should seek to five seconds (5000ms) before the current position"
        )
    }

    @Test
    fun testRewind5SecondsClampsAtStartOfTrack() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val viewModel = playerViewModel(mediaPlayer)
        mediaPlayer.currentPositionMillis = 2_000L
        mediaPlayer.seekTargets.clear()

        viewModel.rewind5Seconds()
        advanceUntilIdle()

        assertEquals(
            listOf(0L),
            mediaPlayer.seekTargets,
            "Rewinding past the start should clamp to 0, never seek negative"
        )
    }

    @Test
    fun testForward5SecondsSeeksForwardFiveThousandMillis() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val viewModel = playerViewModel(mediaPlayer)
        mediaPlayer.currentPositionMillis = 30_000L
        mediaPlayer.durationMillis = 200_000L
        mediaPlayer.seekTargets.clear()

        viewModel.forward5Seconds()
        advanceUntilIdle()

        assertEquals(
            listOf(35_000L),
            mediaPlayer.seekTargets,
            "Forward should seek to five seconds (5000ms) after the current position"
        )
    }

    @Test
    fun testForward5SecondsClampsAtTrackDuration() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val viewModel = playerViewModel(mediaPlayer)
        mediaPlayer.currentPositionMillis = 198_000L
        mediaPlayer.durationMillis = 200_000L
        mediaPlayer.seekTargets.clear()

        viewModel.forward5Seconds()
        advanceUntilIdle()

        assertEquals(
            listOf(200_000L),
            mediaPlayer.seekTargets,
            "Forwarding past the end should clamp to the track duration"
        )
    }

    @Test
    fun testSeekIsSkippedWhenPlayerReportsNoPosition() = runTest {
        val mediaPlayer = FakeMediaPlayer()
        val viewModel = playerViewModel(mediaPlayer)
        mediaPlayer.currentPositionMillis = null
        mediaPlayer.durationMillis = 200_000L
        mediaPlayer.seekTargets.clear()

        viewModel.rewind5Seconds()
        viewModel.forward5Seconds()
        advanceUntilIdle()

        assertTrue(
            mediaPlayer.seekTargets.isEmpty(),
            "Neither seek should fire while the player has no known position"
        )
    }
}
