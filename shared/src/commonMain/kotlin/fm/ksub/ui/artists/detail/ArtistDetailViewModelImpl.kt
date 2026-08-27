package fm.ksub.ui.artists.detail

import fm.ksub.domain.models.Album
import fm.ksub.domain.models.Track
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.ArtistDetailUseCase
import fm.ksub.network.mappers.toTrackItem
import fm.ksub.decompose.artists.detail.ArtistDetailComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ArtistDetailViewModelImpl(
    private val artistId: String,
    private val artistDetailUseCase: ArtistDetailUseCase,
    private val playQueueManager: PlayQueueManager,
    override val onOutput: (ArtistDetailComponent.Output) -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ArtistDetailViewModel() {

    private val viewModelScope = CoroutineScope(ioDispatcher + SupervisorJob())

    private val _state = MutableStateFlow<ArtistDetailState>(ArtistDetailState.Initial)
    override val state: StateFlow<ArtistDetailState> = _state.asStateFlow()

    init {
        loadArtist(artistId)
        observePlaybackState()
        observeUseCaseState()
    }

    override fun loadArtist(artistId: String) {
        viewModelScope.launch {
            artistDetailUseCase.getArtistDetail(artistId)
        }
    }

    private fun observeUseCaseState() {
        viewModelScope.launch {
            artistDetailUseCase.state.collectLatest { useCaseState ->
                when (useCaseState) {
                    ArtistDetailUseCase.State.Idle -> _state.value = ArtistDetailState.Initial
                    ArtistDetailUseCase.State.Loading -> _state.value = ArtistDetailState.Loading
                    is ArtistDetailUseCase.State.Success -> {
                        val currentTrackId = playQueueManager.getCurrentTrack()?.id
                        _state.value = ArtistDetailState.Success(
                            artist = useCaseState.artistDetail, 
                            currentlyPlayingTrackId = currentTrackId,
                            isLoadingMoreSongs = useCaseState.loadingAlbumIds.isNotEmpty()
                        )
                    }
                    is ArtistDetailUseCase.State.Error -> _state.value = ArtistDetailState.Error(useCaseState.message)
                }
            }
        }
    }

    override fun playAll() {
        val currentState = _state.value
        if (currentState is ArtistDetailState.Success) {
            onOutput(ArtistDetailComponent.Output.OnPlayAllSelected(
                currentState.artist.tracks.map { it.toTrackItem() }
            ))
        }
    }

    override fun addToQueue() {
        val currentState = _state.value
        if (currentState is ArtistDetailState.Success) {
            onOutput(ArtistDetailComponent.Output.OnAddToQueue(
                currentState.artist.tracks.map { it.toTrackItem() }
            ))
        }
    }

    override fun playTrack(track: Track) {
        val currentState = _state.value
        if (currentState is ArtistDetailState.Success) {
            val trackItem = track.toTrackItem()
            onOutput(ArtistDetailComponent.Output.OnTrackSelected(
                trackItem,
                currentState.artist.tracks.map { it.toTrackItem() }
            ))
        }
    }

    override fun onAlbumClick(album: Album) {
        onOutput(ArtistDetailComponent.Output.NavigateToAlbumDetail(album))
    }

    override fun onSeeAllAlbumsClick() {
        onOutput(ArtistDetailComponent.Output.NavigateToArtistAlbumList(artistId))
    }

    override fun loadMoreSongs() {
        val currentState = _state.value
        if (currentState is ArtistDetailState.Success) {
            // Find next album to load
            val loadedAlbumNames = currentState.artist.tracks.map { it.album }.toSet()
            val nextAlbum = currentState.artist.albums.find { !loadedAlbumNames.contains(it.name) }
            
            nextAlbum?.let {
                viewModelScope.launch {
                    artistDetailUseCase.loadSongsForAlbum(it.id)
                }
            }
        }
    }

    override fun retry() {
        loadArtist(artistId)
    }

    private fun observePlaybackState() {
        viewModelScope.launch {
            playQueueManager.queueState.collectLatest { _ ->
                val currentState = _state.value
                if (currentState is ArtistDetailState.Success) {
                    val currentTrackId = playQueueManager.getCurrentTrack()?.id
                    _state.value = currentState.copy(currentlyPlayingTrackId = currentTrackId)
                }
            }
        }
    }

    override fun onDestroy() {
        viewModelScope.cancel()
    }
}
