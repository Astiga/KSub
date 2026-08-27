package fm.ksub.ui.library

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.Artist
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.domain.models.Playlist
import fm.ksub.domain.usecases.AlbumListUseCase
import fm.ksub.domain.usecases.ArtistListUseCase
import fm.ksub.domain.usecases.BrowserNavigationUseCase
import fm.ksub.domain.usecases.EntityListState
import fm.ksub.domain.usecases.PlaylistListUseCase
import fm.ksub.ui.dashboard.BrowserState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for the Library screen
 * Manages music folder data and album carousels independently
 */
class LibraryViewModel(
    private val browserNavigationUseCase: BrowserNavigationUseCase,
    private val albumListUseCase: AlbumListUseCase,
    private val artistListUseCase: ArtistListUseCase,
    private val playlistListUseCase: PlaylistListUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main
) : InstanceKeeper.Instance {

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, exception ->
        exception.printStackTrace()
    }

    private val job = SupervisorJob()
    private val viewModelScope = CoroutineScope(dispatcher + coroutineExceptionHandler + job)

    private val _libraryState = MutableStateFlow(LibraryState())
    val libraryState: StateFlow<LibraryState> = _libraryState

    init {
        loadMusicFolders()
        loadAlbumCarousels()
        loadArtistCarousels()
        loadPlaylistCarousels()
        observeCarousel(
            flow = albumListUseCase.albumListState,
            mapToCarousel = { albumState ->
                when (albumState) {
                    is EntityListState.Loading -> CarouselState(isLoading = true, error = null)
                    // Cap at the requested limit: a complete-cache hit (e.g. after the full
                    // album list paginated) returns the entire list, ignoring our limit.
                    is EntityListState.Success -> CarouselState(items = albumState.entities.take(CAROUSEL_LIMIT), isLoading = false, error = null)
                    is EntityListState.Error -> CarouselState(isLoading = false, error = albumState.message)
                    is EntityListState.Initial -> null
                }
            },
            updateLibraryState = { libState, carousel -> libState.copy(albumsAz = carousel) }
        )
        observeCarousel(
            flow = artistListUseCase.artistListState,
            mapToCarousel = { artistState ->
                when (artistState) {
                    is EntityListState.Loading -> CarouselState(isLoading = true, error = null)
                    is EntityListState.Success -> CarouselState(items = artistState.entities.take(CAROUSEL_LIMIT), isLoading = false, error = null)
                    is EntityListState.Error -> CarouselState(isLoading = false, error = artistState.message)
                    is EntityListState.Initial -> null
                }
            },
            updateLibraryState = { libState, carousel -> libState.copy(artistsAz = carousel) }
        )
        observeCarousel(
            flow = playlistListUseCase.playlistListState,
            mapToCarousel = { playlistState ->
                when (playlistState) {
                    is EntityListState.Loading -> CarouselState(isLoading = true, error = null)
                    is EntityListState.Success -> CarouselState(items = playlistState.entities, isLoading = false, error = null)
                    is EntityListState.Error -> CarouselState(isLoading = false, error = playlistState.message)
                    is EntityListState.Initial -> null
                }
            },
            updateLibraryState = { libState, carousel -> libState.copy(playlistsAz = carousel) }
        )
    }

    private fun <S, T> observeCarousel(
        flow: StateFlow<S>,
        mapToCarousel: (S) -> CarouselState<T>?,
        updateLibraryState: (LibraryState, CarouselState<T>) -> LibraryState
    ) {
        viewModelScope.launch {
            flow.collect { state ->
                val carousel = mapToCarousel(state) ?: return@collect
                _libraryState.value = updateLibraryState(_libraryState.value, carousel)
            }
        }
    }

    private fun loadMusicFolders() {
        viewModelScope.launch {
            browserNavigationUseCase.loadRootDirectory()
            browserNavigationUseCase.browserState.collect { browserState ->
                when (browserState) {
                    is BrowserState.Success -> {
                        _libraryState.value = _libraryState.value.copy(
                            musicFolders = _libraryState.value.musicFolders.copy(
                                items = browserState.availableMusicFolders,
                                isLoading = false,
                                error = null
                            )
                        )
                    }
                    is BrowserState.Error -> {
                        _libraryState.value = _libraryState.value.copy(
                            musicFolders = _libraryState.value.musicFolders.copy(
                                isLoading = false,
                                error = browserState.message
                            )
                        )
                    }
                    is BrowserState.Loading -> {
                        _libraryState.value = _libraryState.value.copy(
                            musicFolders = _libraryState.value.musicFolders.copy(
                                isLoading = true,
                                error = null
                            )
                        )
                    }
                    else -> {}
                }
            }
        }
    }

    private fun loadAlbumCarousels() {
        viewModelScope.launch {
            albumListUseCase.fetchAlbums(AlbumSortType.NAME_AZ, limit = CAROUSEL_LIMIT)
        }
    }

    private fun loadArtistCarousels() {
        viewModelScope.launch {
            artistListUseCase.fetchArtists(limit = CAROUSEL_LIMIT)
        }
    }

    private fun loadPlaylistCarousels() {
        viewModelScope.launch {
            playlistListUseCase.fetchPlaylists()
        }
    }

    fun refresh() {
        _libraryState.value = LibraryState()
        loadMusicFolders()
        loadAlbumCarousels()
        loadArtistCarousels()
        loadPlaylistCarousels()
    }

    fun retryLoadAlbums() {
        _libraryState.value = _libraryState.value.copy(
            albumsAz = _libraryState.value.albumsAz.copy(isLoading = true, error = null)
        )
        loadAlbumCarousels()
    }

    fun retryLoadArtists() {
        _libraryState.value = _libraryState.value.copy(
            artistsAz = _libraryState.value.artistsAz.copy(isLoading = true, error = null)
        )
        loadArtistCarousels()
    }

    fun retryLoadMusicFolders() {
        _libraryState.value = _libraryState.value.copy(
            musicFolders = _libraryState.value.musicFolders.copy(isLoading = true, error = null)
        )
        loadMusicFolders()
    }

    fun retryLoadPlaylists() {
        _libraryState.value = _libraryState.value.copy(
            playlistsAz = _libraryState.value.playlistsAz.copy(isLoading = true, error = null)
        )
        loadPlaylistCarousels()
    }

    override fun onDestroy() {
        viewModelScope.cancel()
    }

    companion object {
        private const val CAROUSEL_LIMIT = 30
    }
}
