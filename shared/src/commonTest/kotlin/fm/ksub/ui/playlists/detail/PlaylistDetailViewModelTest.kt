package fm.ksub.ui.playlists.detail

import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.domain.models.Playlist
import fm.ksub.domain.models.PlaylistDetail
import fm.ksub.domain.models.Track
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.PlaylistDetailUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistDetailViewModelTest {

    private val testPlaylist = PlaylistDetail(
        playlist = Playlist(
            id = "playlist1",
            name = "Test Playlist",
            coverArtUrl = null,
            songCount = 1,
            duration = 300
        ),
        tracks = listOf(
            Track(
                id = "track1",
                title = "Track 1",
                album = "Album 1",
                artist = "Artist 1",
                track = null,
                year = null,
                genre = null,
                size = 0L,
                contentType = "audio/mpeg",
                suffix = "mp3",
                duration = 300,
                bitRate = 320,
                path = "path/1",
                streamUrl = "http://example.com/stream/track1",
                coverArtUrl = null
            )
        )
    )

    private fun createMockUseCase(
        playlistToReturn: PlaylistDetail? = null,
        shouldFail: Boolean = false
    ): PlaylistDetailUseCase {
        return object : PlaylistDetailUseCase {
            override suspend fun getPlaylist(playlistId: String): Result<PlaylistDetail> {
                return if (shouldFail) {
                    Result.failure(Exception("Error"))
                } else if (playlistToReturn != null) {
                    Result.success(playlistToReturn)
                } else {
                    Result.failure(Exception("Not found"))
                }
            }
        }
    }

    private fun createMockPlayQueueManager(): PlayQueueManager {
        return PlayQueueManager()
    }

    @Test
    fun testLoadPlaylistSuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val outputs = mutableListOf<PlaylistDetailComponent.Output>()
            val viewModel = PlaylistDetailViewModelImpl(
                playlistId = "playlist1",
                playlistDetailUseCase = createMockUseCase(playlistToReturn = testPlaylist),
                playQueueManager = createMockPlayQueueManager(),
                onOutput = { outputs.add(it) },
                ioDispatcher = testDispatcher
            )
            advanceUntilIdle()
            val state = viewModel.state.value
            assertIs<PlaylistDetailState.Success>(state)
            assertEquals("Test Playlist", state.playlist.name)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testLoadPlaylistFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val viewModel = PlaylistDetailViewModelImpl(
                playlistId = "playlist1",
                playlistDetailUseCase = createMockUseCase(shouldFail = true),
                playQueueManager = createMockPlayQueueManager(),
                onOutput = {},
                ioDispatcher = testDispatcher
            )
            advanceUntilIdle()
            assertIs<PlaylistDetailState.Error>(viewModel.state.value)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
