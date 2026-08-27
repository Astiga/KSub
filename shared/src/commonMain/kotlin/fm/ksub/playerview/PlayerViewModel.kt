package fm.ksub.playerview

import androidx.compose.material3.SnackbarDuration
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import fm.ksub.ui.common.SnackbarRequest
import fm.ksub.ui.common.UiText
import fm.ksub.decompose.player.PlayerComponent
import fm.ksub.domain.models.TrackItem
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.playqueue.PlayQueueState
import fm.ksub.logging.AppLogger
import fm.ksub.logging.LogThrottle
import fm.ksub.network.redactCredentials
import fm.ksub.player.MediaPlayer
import fm.ksub.player.MediaPlayerListener
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.added_n_tracks_to_queue
import fm.ksub.shared.generated.resources.queue_cleared
import fm.ksub.shared.generated.resources.replaced_queue_with_n_tracks
import fm.ksub.shared.generated.resources.undo
import kotlin.time.TimeSource

/** Step used by the rewind/forward buttons, in milliseconds. */
private const val SEEK_STEP_MILLIS = 5000L

class PlayerViewModel(
    private val mediaPlayerController: MediaPlayer,
    private val playQueueManager: PlayQueueManager,
    trackList: List<TrackItem>,
    selectedTrack: String,
    playerInputs: SharedFlow<PlayerComponent.Input>,
    private val logger: AppLogger
) : InstanceKeeper.Instance {

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, exception ->
        exception.printStackTrace()
    }

    private val job = SupervisorJob()
    private val viewModelScope = CoroutineScope(Dispatchers.Main + coroutineExceptionHandler + job)

    val playerViewState = MutableStateFlow(
        PlayerViewState(
            trackList = trackList,
            playingTrackId = selectedTrack,
            isPlaying = false
        )
    )

    // Expose queue state for UI
    val queueState = playQueueManager.queueState

    private val _snackbarRequests = MutableStateFlow<SnackbarRequest?>(null)

    /**
     * Snackbars this view model wants shown. The UI layer resolves the [UiText] and displays them;
     * see `PlayerSnackbarEffect`.
     */
    val snackbarRequests: StateFlow<SnackbarRequest?> = _snackbarRequests

    private var nextSnackbarId = 0L

    private fun showSnackbar(
        message: UiText,
        actionLabel: UiText? = null,
        duration: SnackbarDuration = SnackbarDuration.Short,
        withDismissAction: Boolean = false,
        onAction: (() -> Unit)? = null
    ) {
        _snackbarRequests.value = SnackbarRequest(
            id = nextSnackbarId++,
            message = message,
            actionLabel = actionLabel,
            duration = duration,
            withDismissAction = withDismissAction,
            onAction = onAction
        )
    }

    // Undo stack for queue operations
    private var undoQueueState: PlayQueueState? = null

    private val playbackStateThrottle = LogThrottle(2_000L)
    private val timeSourceMark = TimeSource.Monotonic.markNow()
    private fun monotonicMillis(): Long = timeSourceMark.elapsedNow().inWholeMilliseconds

    private val mediaPlayerListener = object : MediaPlayerListener {
        override fun onReady() {
            logger.info("PlayerViewModel", "MediaPlayerListener.onReady() called")
            updatePlayerState {
                it.copy(
                    isBuffering = false,
                    errorState = false,  // Clear errors on successful ready
                    errorMessage = null
                )
            }
            mediaPlayerController.start()
        }

        override fun onAudioCompleted() {
            logger.info("PlayerViewModel", "MediaPlayerListener.onAudioCompleted() called")
            updatePlayerState {
                it.copy(
                    isPlaying = false
                )
            }
        }

        override fun onError() {
            logger.error("PlayerViewModel", "MediaPlayerListener.onError() called - playback error occurred")
            updatePlayerState {
                it.copy(
                    errorState = true,
                    isBuffering = false,
                    isPlaying = false
                )
            }
        }

        override fun onError(errorMessage: String) {
            val safeMessage = errorMessage.redactCredentials()
            logger.error("PlayerViewModel", "Error occurred - $safeMessage")

            // Upstream player text, passed through after credential redaction — it can embed the
            // stream URL, which carries the user's password.
            showSnackbar(
                message = UiText.Raw(safeMessage),
                withDismissAction = true
            )

            // Update state (still needed for other UI or logic if any, but removing specific error handling from UI)
            val newState = playerViewState.value.copy(
                errorState = true,
                errorMessage = safeMessage,
                isBuffering = false,
                isPlaying = false
            )
            playerViewState.value = newState
        }

        override fun onTrackChanged(trackId: String) {
            logger.info("PlayerViewModel", "MediaPlayerListener.onTrackChanged() called - new track: $trackId")
            updatePlayerState {
                it.copy(
                    playingTrackId = trackId,
                    errorState = false  // Clear errors on track change
                )
            }
        }

        override fun onBufferingStateChanged(isBuffering: Boolean) {
            updatePlayerState {
                it.copy(
                    isBuffering = if (it.errorState) false else isBuffering
                )
            }
        }

        override fun onPlaybackStateChanged(isPlaying: Boolean) {
            if (playbackStateThrottle.shouldLog("playbackState", monotonicMillis())) {
                logger.debug("PlayerViewModel", "onPlaybackStateChanged isPlaying=$isPlaying")
            }
            updatePlayerState {
                it.copy(
                    isPlaying = isPlaying
                )
            }
        }

        // New event-driven callbacks
        override fun onPositionChanged(position: Long, duration: Long?) {
            updatePlayerState {
                it.copy(
                    currentPosition = position,
                    duration = duration
                    // Preserve errorState and errorMessage
                )
            }
        }

        override fun onDurationChanged(duration: Long?) {
            updatePlayerState {
                it.copy(
                    duration = duration
                    // Preserve errorState and errorMessage
                )
            }
        }

        override fun onPlaybackStarted() {
            logger.info("PlayerViewModel", "MediaPlayerListener.onPlaybackStarted() called")
            updatePlayerState {
                it.copy(
                    isPlaying = true,
                    isBuffering = false,
                    errorState = false,  // Clear errors on successful playback start
                    errorMessage = null
                )
            }
        }

        override fun onPlaybackPaused() {
            logger.info("PlayerViewModel", "MediaPlayerListener.onPlaybackPaused() called")
            updatePlayerState {
                it.copy(
                    isPlaying = false
                    // Preserve errorState - pause doesn't clear errors
                )
            }
        }

        override fun onSeekCompleted(position: Long) {
            logger.info("PlayerViewModel", "MediaPlayerListener.onSeekCompleted() called - position: $position")
            updatePlayerState {
                it.copy(
                    currentPosition = position
                    // Preserve errorState and errorMessage
                )
            }
        }
    }

    // Keep only the functional updatePlayerState for event handlers
    private fun updatePlayerState(transform: (PlayerViewState) -> PlayerViewState) {
        playerViewState.value = transform(playerViewState.value)
    }

    fun playTrack(trackId: String) {
        val track = playerViewState.value.trackList.find { it.id == trackId }
        if (track == null) {
            logger.error("PlayerViewModel", "playTrack() ERROR - track not found: $trackId")
            logger.debug("PlayerViewModel", "available tracks: ${playerViewState.value.trackList.map { "${it.id}:${it.name}" }}")
            return
        }


        updatePlayerState {
            it.copy(
                isBuffering = true,
                errorState = false,
                errorMessage = null
            )
        }
        mediaPlayerController.prepare(track, mediaPlayerListener)
    }

    fun togglePlayPause() {
        val wasPlaying = mediaPlayerController.isPlaying()
        logger.info("PlayerViewModel", "togglePlayPause() called - currently playing: $wasPlaying")

        if (wasPlaying) {
            mediaPlayerController.pause()
        } else {
            // If no track is currently prepared, prepare the first one from the queue
            if (playerViewState.value.playingTrackId.isEmpty()) {
                val queueState = playQueueManager.queueState.value
                val currentTrack = queueState.tracks.getOrNull(queueState.currentIndex)
                if (currentTrack != null) {
                    logger.info("PlayerViewModel", "togglePlayPause() - no track prepared, preparing first track: ${currentTrack.name}")
                    playTrack(currentTrack.id)
                    return  // playTrack will handle starting via onReady callback
                }
            }
            mediaPlayerController.start()
        }
        // Removed updatePlayerState() - events will handle state updates
    }

    fun playNextTrack() {
        mediaPlayerController.playNextTrack()
        // Removed updatePlayerState() - events will handle state updates
    }

    fun playPreviousTrack() {
        mediaPlayerController.playPreviousTrack()
        // Removed updatePlayerState() - events will handle state updates
    }

    fun playTrackAtIndex(index: Int) {
        logger.info("PlayerViewModel", "playTrackAtIndex() called for index: $index")

        // Update PlayQueueManager index and get track
        val track = playQueueManager.jumpToIndex(index)

        if (track == null) {
            logger.error("PlayerViewModel", "playTrackAtIndex() ERROR - track not found at index: $index")
            return
        }

        // Go through full playTrack flow to ensure track is prepared with listener
        playTrack(track.id)
    }

    fun canMoveNext(): Boolean = playQueueManager.hasNext()

    fun canMovePrevious(): Boolean = playQueueManager.hasPrevious()

    init {
        viewModelScope.launch {
            playerInputs.collectLatest {
                when (it) {
                    is PlayerComponent.Input.PlayTrack -> {
                        logger.info("PlayerViewModel", "received PlayTrack input - trackId: ${it.trackId}, tracksList size: ${it.tracksList.size}")
                        val newState = playerViewState.value.copy(
                            playingTrackId = it.trackId,
                            trackList = it.tracksList
                        )
                        playerViewState.value = newState

                        mediaPlayerController.setTrackList(it.tracksList, it.trackId)
                        playTrack(it.trackId)
                    }

                    is PlayerComponent.Input.UpdateTracks -> {
                        logger.info("PlayerViewModel", "received UpdateTracks input - tracksList size: ${it.tracksList.size}")
                        val newState = playerViewState.value.copy(trackList = it.tracksList)
                        playerViewState.value = newState

                        mediaPlayerController.setTrackList(it.tracksList, newState.playingTrackId)
                    }

                    is PlayerComponent.Input.PlayNow -> {
                        logger.info("PlayerViewModel", "received PlayNow input - track: ${it.track.name}")
                        playQueueManager.playNow(it.track)

                        // Update state with new queue
                        val newState = playerViewState.value.copy(
                            playingTrackId = it.track.id,
                            trackList = listOf(it.track)
                        )
                        playerViewState.value = newState

                        // Notify MediaPlayerController
                        mediaPlayerController.setTrackList(listOf(it.track), it.track.id)
                        playTrack(it.track.id)
                    }

                    is PlayerComponent.Input.AddToQueue -> {
                        logger.info("PlayerViewModel", "received AddToQueue input - track: ${it.track.name}")
                        playQueueManager.addToQueue(it.track)

                        // Update state with new queue
                        val queueState = playQueueManager.queueState.value
                        val newState = playerViewState.value.copy(
                            trackList = queueState.tracks
                        )
                        playerViewState.value = newState

                        // Notify MediaPlayerController (preserve current track)
                        mediaPlayerController.setTrackList(
                            queueState.tracks,
                            playerViewState.value.playingTrackId
                        )
                    }

                    is PlayerComponent.Input.PlayAllTracks -> {
                        val trackCount = playQueueManager.playNowWithTracks(it.tracks)

                        if (trackCount > 0) {
                            // Update state with new queue
                            val queueState = playQueueManager.queueState.value
                            val firstTrack = queueState.tracks.firstOrNull()

                            if (firstTrack != null) {
                                val newState = playerViewState.value.copy(
                                    playingTrackId = firstTrack.id,
                                    trackList = queueState.tracks
                                )
                                playerViewState.value = newState

                                // Notify MediaPlayerController
                                mediaPlayerController.setTrackList(queueState.tracks, firstTrack.id)
                                playTrack(firstTrack.id)

                                // Show snackbar
                                showSnackbar(
                                    UiText.Resource(
                                        Res.string.replaced_queue_with_n_tracks,
                                        listOf(trackCount)
                                    )
                                )
                            }
                        }
                    }

                    is PlayerComponent.Input.AddAllTracks -> {
                        logger.info("PlayerViewModel", "received AddAllTracks input - ${it.tracks.size} tracks")
                        val trackCount = playQueueManager.addTracksToQueue(it.tracks)

                        if (trackCount > 0) {
                            // Update state with new queue
                            val queueState = playQueueManager.queueState.value
                            val newState = playerViewState.value.copy(
                                trackList = queueState.tracks
                            )
                            playerViewState.value = newState

                            // Notify MediaPlayerController (preserve current track)
                            mediaPlayerController.setTrackList(
                                queueState.tracks,
                                playerViewState.value.playingTrackId
                            )

                            // Show snackbar
                            showSnackbar(
                                UiText.Resource(
                                    Res.string.added_n_tracks_to_queue,
                                    listOf(trackCount)
                                )
                            )
                        }
                    }
                }
            }
        }

        logger.info("PlayerViewModel", "init - setting initial trackList (${trackList.size} tracks) with selectedTrack: $selectedTrack")
        mediaPlayerController.setTrackList(trackList, selectedTrack)

        if (selectedTrack.isNotEmpty()) {
            logger.info("PlayerViewModel", "init - playing initial track: $selectedTrack")
            playTrack(selectedTrack)
        } else {
            logger.info("PlayerViewModel", "init - no initial track to play")
        }
    }

    fun rewind5Seconds() {
        mediaPlayerController.getCurrentPosition()?.let {
            (it - SEEK_STEP_MILLIS).coerceAtLeast(0).let(mediaPlayerController::seekTo)
        }
        // Removed updatePlayerState() - onSeekCompleted event will handle state updates
    }

    fun forward5Seconds() {
        mediaPlayerController.getCurrentPosition()?.let { currentPosition ->
            mediaPlayerController.getDuration()?.let { duration ->
                (currentPosition + SEEK_STEP_MILLIS).coerceAtMost(duration)
                    .let(mediaPlayerController::seekTo)
            }
        }
        // Removed updatePlayerState() - onSeekCompleted event will handle state updates
    }

    fun setBuffering(isBuffering: Boolean) {
        val newState = playerViewState.value.copy(
            isBuffering = isBuffering
        )
        playerViewState.value = newState
    }

    fun removeTrack(index: Int) {
        logger.info("PlayerViewModel", "removeTrack() called for index: $index")

        val removalResult = playQueueManager.removeFromQueue(index) ?: run {
            logger.warn("PlayerViewModel", "removeTrack() - invalid index")
            return
        }

        // Update PlayerViewModel state with new queue
        val newQueueState = playQueueManager.queueState.value
        playerViewState.value = playerViewState.value.copy(
            trackList = newQueueState.tracks,
            playingTrackId = newQueueState.tracks.getOrNull(newQueueState.currentIndex)?.id ?: ""
        )

        // Update MediaPlayerController with new track list
        mediaPlayerController.setTrackList(
            newQueueState.tracks,
            newQueueState.tracks.getOrNull(newQueueState.currentIndex)?.id ?: ""
        )

        // Handle currently playing track removal
        if (removalResult.wasCurrentTrack) {
            if (removalResult.newCurrentTrack != null) {
                // Seamlessly transition to next track
                logger.info("PlayerViewModel", "removed current track, transitioning to: ${removalResult.newCurrentTrack.name}")
                playTrack(removalResult.newCurrentTrack.id)
            } else {
                // No more tracks - stop playback
                logger.info("PlayerViewModel", "removed last track, stopping playback")
                mediaPlayerController.pause()
                updatePlayerState {
                    it.copy(
                        isPlaying = false,
                        playingTrackId = ""
                    )
                }
            }
        }
    }

    /**
     * Reorders a track in the play queue.
     * Coordinates the reorder across PlayQueueManager and MediaPlayerController.
     */
    fun reorderTrack(fromIndex: Int, toIndex: Int) {
        logger.info("PlayerViewModel", "reorderTrack() called - from: $fromIndex, to: $toIndex")

        val success = playQueueManager.reorderTrack(fromIndex, toIndex)
        if (!success) {
            logger.warn("PlayerViewModel", "reorderTrack() - invalid indices")
            return
        }

        // Update PlayerViewModel state with new queue
        val newQueueState = playQueueManager.queueState.value
        playerViewState.value = playerViewState.value.copy(
            trackList = newQueueState.tracks,
            playingTrackId = newQueueState.tracks.getOrNull(newQueueState.currentIndex)?.id ?: ""
        )

        // Update MediaPlayerController with new track list
        mediaPlayerController.setTrackList(
            newQueueState.tracks,
            newQueueState.tracks.getOrNull(newQueueState.currentIndex)?.id ?: ""
        )

        logger.info("PlayerViewModel", "reorderTrack() - complete, new currentIndex: ${newQueueState.currentIndex}")
    }

    /**
     * Clears all tracks from the play queue.
     * Shows a snackbar with undo action.
     */
    fun clearQueue() {
        logger.info("PlayerViewModel", "clearQueue() called")

        val currentQueue = playQueueManager.queueState.value

        // Don't clear if already empty
        if (currentQueue.tracks.isEmpty()) {
            logger.info("PlayerViewModel", "clearQueue() - queue already empty")
            return
        }

        // Save current state for undo
        undoQueueState = currentQueue

        // Clear the queue in PlayQueueManager (this updates queueState which drives the UI)
        playQueueManager.clearQueue()

        // Stop playback
        mediaPlayerController.pause()
        updatePlayerState {
            it.copy(isPlaying = false)
        }

        // Show snackbar with undo action
        showSnackbar(
            message = UiText.Resource(Res.string.queue_cleared),
            actionLabel = UiText.Resource(Res.string.undo),
            onAction = { undoClearQueue() }
        )
    }

    /**
     * Restores the queue from the last clear operation.
     */
    private fun undoClearQueue() {
        logger.info("PlayerViewModel", "undoClearQueue() called")

        val savedState = undoQueueState ?: run {
            logger.warn("PlayerViewModel", "undoClearQueue() - no saved state")
            return
        }

        // Restore the queue (this updates queueState which drives the UI)
        playQueueManager.restoreQueue(savedState)

        // Resume playing the current track
        val currentTrack = savedState.tracks.getOrNull(savedState.currentIndex)
        if (currentTrack != null) {
            playTrack(currentTrack.id)
        }

        // Clear undo state (can't undo an undo)
        undoQueueState = null
    }

    override fun onDestroy() {
        viewModelScope.cancel()
    }
}
