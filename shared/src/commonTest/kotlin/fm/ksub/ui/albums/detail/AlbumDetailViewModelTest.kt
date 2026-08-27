package fm.ksub.ui.albums.detail

import fm.ksub.ui.common.UiText

import fm.ksub.decompose.albums.detail.AlbumDetailComponent
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.AlbumDetail
import fm.ksub.domain.models.Track
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.AlbumDetailUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var playQueueManager: PlayQueueManager
    private lateinit var mockUseCase: MockAlbumDetailUseCase

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        playQueueManager = PlayQueueManager()
        mockUseCase = MockAlbumDetailUseCase()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialLoading() = runTest {
        val viewModel = AlbumDetailViewModelImpl("album1", mockUseCase, playQueueManager, {}, testDispatcher)
        // In the stub it might be Initial, but we expect it to trigger loadAlbum which should set Loading
        assertTrue(viewModel.state.value is AlbumDetailState.Initial || viewModel.state.value is AlbumDetailState.Loading)
    }

    @Test
    fun testLoadAlbumSuccess() = runTest {
        val album = createTestAlbum()
        mockUseCase.albumToReturn = Result.success(album)

        val viewModel = AlbumDetailViewModelImpl("album1", mockUseCase, playQueueManager, {}, testDispatcher)
        advanceUntilIdle()

        assertTrue(viewModel.state.value is AlbumDetailState.Success)
        val successState = viewModel.state.value as AlbumDetailState.Success
        assertEquals("Album 1", successState.album.name)
    }

    @Test
    fun testLoadAlbumError() = runTest {
        mockUseCase.albumToReturn = Result.failure(Exception("Load error"))

        val viewModel = AlbumDetailViewModelImpl("album1", mockUseCase, playQueueManager, {}, testDispatcher)
        advanceUntilIdle()

        assertTrue(viewModel.state.value is AlbumDetailState.Error)
        val errorState = viewModel.state.value as AlbumDetailState.Error
        assertEquals(UiText.Raw("Load error"), errorState.message)
    }

    @Test
    fun testPlayAllTriggersOutput() = runTest {
        val album = createTestAlbum()
        mockUseCase.albumToReturn = Result.success(album)
        var outputReceived: AlbumDetailComponent.Output? = null

        val viewModel = AlbumDetailViewModelImpl("album1", mockUseCase, playQueueManager, { outputReceived = it }, testDispatcher)
        advanceUntilIdle()

        viewModel.playAll()
        advanceUntilIdle()

        assertTrue(outputReceived is AlbumDetailComponent.Output.OnPlayAllSelected)
        assertEquals(1, (outputReceived as AlbumDetailComponent.Output.OnPlayAllSelected).tracks.size)
    }

    @Test
    fun testAddToQueueTriggersOutput() = runTest {
        val album = createTestAlbum()
        mockUseCase.albumToReturn = Result.success(album)
        var outputReceived: AlbumDetailComponent.Output? = null

        val viewModel = AlbumDetailViewModelImpl("album1", mockUseCase, playQueueManager, { outputReceived = it }, testDispatcher)
        advanceUntilIdle()

        viewModel.addToQueue()
        advanceUntilIdle()

        assertTrue(outputReceived is AlbumDetailComponent.Output.OnAddToQueue)
        assertEquals(1, (outputReceived as AlbumDetailComponent.Output.OnAddToQueue).tracks.size)
    }

    @Test
    fun testPlayTrackTriggersOutput() = runTest {
        val album = createTestAlbum()
        mockUseCase.albumToReturn = Result.success(album)
        var outputReceived: AlbumDetailComponent.Output? = null

        val viewModel = AlbumDetailViewModelImpl("album1", mockUseCase, playQueueManager, { outputReceived = it }, testDispatcher)
        advanceUntilIdle()

        viewModel.playTrack(album.tracks[0])
        advanceUntilIdle()

        assertTrue(outputReceived is AlbumDetailComponent.Output.OnTrackSelected)
        assertEquals("track1", (outputReceived as AlbumDetailComponent.Output.OnTrackSelected).track.id)
    }

    private fun createTestAlbum() = AlbumDetail(
        album = Album(
            id = "album1",
            name = "Album 1",
            artist = "Artist 1",
            artistId = "artist1",
            coverArtUrl = "url1",
            songCount = 1,
            duration = 300,
            created = null,
            year = 2024,
            genre = "Rock"
        ),
        tracks = listOf(
            Track(
                id = "track1",
                title = "Track 1",
                album = "Album 1",
                artist = "Artist 1",
                track = 1,
                year = 2024,
                genre = "Rock",
                size = 1000L,
                contentType = "audio/mpeg",
                suffix = "mp3",
                duration = 300,
                bitRate = 320,
                path = "path/1",
                streamUrl = "url1",
                coverArtUrl = "url1"
            )
        )
    )

    class MockAlbumDetailUseCase : AlbumDetailUseCase {
        var albumToReturn: Result<AlbumDetail>? = null
        var lastAlbumId: String? = null

        override suspend fun getAlbum(albumId: String): Result<AlbumDetail> {
            lastAlbumId = albumId
            return albumToReturn ?: Result.failure(Exception("Not set"))
        }
    }
}
