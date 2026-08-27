package fm.ksub.ui.library

import fm.ksub.ui.common.UiText

import fm.ksub.ui.dashboard.BrowserState
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.domain.models.Artist
import fm.ksub.domain.models.Playlist
import fm.ksub.domain.usecases.AlbumListUseCase
import fm.ksub.domain.usecases.ArtistListUseCase
import fm.ksub.domain.usecases.EntityListState
import fm.ksub.domain.usecases.BrowserNavigationUseCase
import fm.ksub.domain.usecases.PlaylistListUseCase
import fm.ksub.network.models.subsonic.MusicDirectoryChild
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

    private class MockBrowserNavigationUseCase : BrowserNavigationUseCase {
        private val _browserState = MutableStateFlow<BrowserState>(BrowserState.Idle)
        override val browserState: StateFlow<BrowserState> = _browserState

        override suspend fun loadRootDirectory() {
            _browserState.value = BrowserState.Success(
                data = emptyList(),
                playingTrackId = "-1",
                navigationStack = emptyList(),
                availableMusicFolders = emptyList(),
                selectedMusicFolderId = null
            )
        }

        override suspend fun navigateToDirectory(directory: MusicDirectoryChild) {}
        override suspend fun navigateBack() {}
        override suspend fun updatePlayingTrackId(trackId: String) {}
        override suspend fun setSelectedMusicFolder(musicFolderId: Int?) {}
        override suspend fun getTracksInDirectory(directoryId: String): List<MusicDirectoryChild> = emptyList()
    }

    private class MockAlbumListUseCase(
        private val albumsToReturn: List<Album> = emptyList()
    ) : AlbumListUseCase {
        private val _state = MutableStateFlow<EntityListState<Album, AlbumSortType>>(EntityListState.Initial)
        override val albumListState: StateFlow<EntityListState<Album, AlbumSortType>> = _state

        override suspend fun fetchAlbums(sortType: AlbumSortType, limit: Int) {
            _state.value = EntityListState.Success(albumsToReturn)
        }

        override suspend fun fetchMoreAlbums() {}
        override suspend fun fetchAlbumsByArtist(artistId: String) {}
    }

    private class MockArtistListUseCase(
        private val artistsToReturn: List<Artist> = emptyList()
    ) : ArtistListUseCase {
        private val _state = MutableStateFlow<EntityListState<Artist, Unit>>(EntityListState.Initial)
        override val artistListState: StateFlow<EntityListState<Artist, Unit>> = _state

        override suspend fun fetchArtists(limit: Int) {
            _state.value = EntityListState.Success(artistsToReturn)
        }

        override suspend fun fetchMoreArtists() {}

        override fun getCachedArtists(): List<Artist>? = null
    }

    private class MockPlaylistListUseCase(
        private val playlistsToReturn: List<Playlist> = emptyList(),
        private val shouldFail: Boolean = false,
        var fetchCount: Int = 0
    ) : PlaylistListUseCase {
        private val _state = MutableStateFlow<EntityListState<Playlist, Unit>>(EntityListState.Initial)
        override val playlistListState: StateFlow<EntityListState<Playlist, Unit>> = _state

        override suspend fun fetchPlaylists() {
            fetchCount++
            if (shouldFail) {
                _state.value = EntityListState.Error(UiText.Raw("Failed to fetch playlists: API Error"))
            } else {
                _state.value = EntityListState.Success(playlistsToReturn)
            }
        }
    }

    @Test
    fun testViewModelLoadsPlaylistsOnInit() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val testPlaylists = listOf(
                Playlist(id = "1", name = "My Playlist", coverArtUrl = null, songCount = 5)
            )
            val mockPlaylistUseCase = MockPlaylistListUseCase(playlistsToReturn = testPlaylists)

            val viewModel = LibraryViewModel(
                browserNavigationUseCase = MockBrowserNavigationUseCase(),
                albumListUseCase = MockAlbumListUseCase(),
                artistListUseCase = MockArtistListUseCase(),
                playlistListUseCase = mockPlaylistUseCase,
                dispatcher = testDispatcher
            )

            advanceUntilIdle()

            val state = viewModel.libraryState.value
            assertTrue(state.playlistsAz.items.isNotEmpty())
            assertEquals("My Playlist", state.playlistsAz.items[0].name)
            assertEquals(false, state.playlistsAz.isLoading)
            assertNull(state.playlistsAz.error)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testAlbumCarouselCapsItemsAtRequestedLimit() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            // Simulates a cache hit returning the full paginated list (more than the
            // carousel's 30-album limit). The carousel must not render the whole list.
            val albums = (1..35).map {
                fm.ksub.domain.models.Album(
                    id = it.toString(),
                    name = "Album $it",
                    artist = "Artist",
                    artistId = null,
                    coverArtUrl = null,
                    songCount = 0,
                    duration = 0,
                    created = null,
                    year = null,
                    genre = null
                )
            }

            val viewModel = LibraryViewModel(
                browserNavigationUseCase = MockBrowserNavigationUseCase(),
                albumListUseCase = MockAlbumListUseCase(albumsToReturn = albums),
                artistListUseCase = MockArtistListUseCase(),
                playlistListUseCase = MockPlaylistListUseCase(),
                dispatcher = testDispatcher
            )

            advanceUntilIdle()

            assertEquals(30, viewModel.libraryState.value.albumsAz.items.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testArtistCarouselCapsItemsAtThirty() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            // Simulates a cache hit returning the full paginated artist list (more than the
            // carousel's 30 limit). The carousel must render only the first 30.
            val artists = (1..35).map { Artist(id = it.toString(), name = "Artist $it") }

            val viewModel = LibraryViewModel(
                browserNavigationUseCase = MockBrowserNavigationUseCase(),
                albumListUseCase = MockAlbumListUseCase(),
                artistListUseCase = MockArtistListUseCase(artistsToReturn = artists),
                playlistListUseCase = MockPlaylistListUseCase(),
                dispatcher = testDispatcher
            )

            advanceUntilIdle()

            assertEquals(30, viewModel.libraryState.value.artistsAz.items.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testPlaylistLoadingErrorDoesNotAffectOtherCarousels() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockPlaylistUseCase = MockPlaylistListUseCase(shouldFail = true)

            val viewModel = LibraryViewModel(
                browserNavigationUseCase = MockBrowserNavigationUseCase(),
                albumListUseCase = MockAlbumListUseCase(),
                artistListUseCase = MockArtistListUseCase(),
                playlistListUseCase = mockPlaylistUseCase,
                dispatcher = testDispatcher
            )

            advanceUntilIdle()

            val state = viewModel.libraryState.value
            assertTrue(state.playlistsAz.error != null)
            assertEquals(false, state.albumsAz.isLoading)
            assertEquals(false, state.artistsAz.isLoading)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testRefreshReloadsPlaylists() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockPlaylistUseCase = MockPlaylistListUseCase()

            val viewModel = LibraryViewModel(
                browserNavigationUseCase = MockBrowserNavigationUseCase(),
                albumListUseCase = MockAlbumListUseCase(),
                artistListUseCase = MockArtistListUseCase(),
                playlistListUseCase = mockPlaylistUseCase,
                dispatcher = testDispatcher
            )

            advanceUntilIdle()
            val initialFetchCount = mockPlaylistUseCase.fetchCount

            viewModel.refresh()
            advanceUntilIdle()

            assertTrue(mockPlaylistUseCase.fetchCount > initialFetchCount)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testRetryReloadsPlaylists() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockPlaylistUseCase = MockPlaylistListUseCase(shouldFail = true)

            val viewModel = LibraryViewModel(
                browserNavigationUseCase = MockBrowserNavigationUseCase(),
                albumListUseCase = MockAlbumListUseCase(),
                artistListUseCase = MockArtistListUseCase(),
                playlistListUseCase = mockPlaylistUseCase,
                dispatcher = testDispatcher
            )

            advanceUntilIdle()
            val fetchCountAfterInit = mockPlaylistUseCase.fetchCount
            assertTrue(viewModel.libraryState.value.playlistsAz.error != null)

            viewModel.retryLoadPlaylists()
            advanceUntilIdle()

            assertTrue(mockPlaylistUseCase.fetchCount > fetchCountAfterInit)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
