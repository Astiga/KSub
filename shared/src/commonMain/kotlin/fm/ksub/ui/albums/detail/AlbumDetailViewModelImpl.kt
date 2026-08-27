package fm.ksub.ui.albums.detail

import fm.ksub.ui.common.UiText

import fm.ksub.domain.models.Track
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.AlbumDetailUseCase
import fm.ksub.network.mappers.toTrackItem
import fm.ksub.network.redactCredentials
import fm.ksub.decompose.albums.detail.AlbumDetailComponent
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

class AlbumDetailViewModelImpl(
    private val albumId: String,
    private val albumDetailUseCase: AlbumDetailUseCase,
    private val playQueueManager: PlayQueueManager,
    override val onOutput: (AlbumDetailComponent.Output) -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AlbumDetailViewModel() {

    private val viewModelScope = CoroutineScope(ioDispatcher + SupervisorJob())

    private val _state = MutableStateFlow<AlbumDetailState>(AlbumDetailState.Initial)
    override val state: StateFlow<AlbumDetailState> = _state.asStateFlow()

    init {
        loadAlbum(albumId)
        observePlaybackState()
    }

    override fun loadAlbum(albumId: String) {
        _state.value = AlbumDetailState.Loading
        viewModelScope.launch {
            albumDetailUseCase.getAlbum(albumId)
                .onSuccess { album ->
                    val currentTrackId = playQueueManager.getCurrentTrack()?.id
                    _state.value = AlbumDetailState.Success(album, currentTrackId)
                }
                .onFailure { error ->
                    _state.value = AlbumDetailState.Error(error.message?.let { UiText.Raw(it.redactCredentials()) })
                }
        }
    }

    override fun playAll() {
        val currentState = _state.value
        if (currentState is AlbumDetailState.Success) {
            onOutput(AlbumDetailComponent.Output.OnPlayAllSelected(
                currentState.album.tracks.map { it.toTrackItem() }
            ))
        }
    }

    override fun addToQueue() {
        val currentState = _state.value
        if (currentState is AlbumDetailState.Success) {
            onOutput(AlbumDetailComponent.Output.OnAddToQueue(
                currentState.album.tracks.map { it.toTrackItem() }
            ))
        }
    }

    override fun playTrack(track: Track) {
        val currentState = _state.value
        if (currentState is AlbumDetailState.Success) {
            val trackItem = track.toTrackItem()
            onOutput(AlbumDetailComponent.Output.OnTrackSelected(
                trackItem,
                listOf(trackItem)
            ))
        }
    }

    override fun retry() {
        loadAlbum(albumId)
    }

    private fun observePlaybackState() {
        viewModelScope.launch {
            playQueueManager.queueState.collectLatest { _ ->
                val currentState = _state.value
                if (currentState is AlbumDetailState.Success) {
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