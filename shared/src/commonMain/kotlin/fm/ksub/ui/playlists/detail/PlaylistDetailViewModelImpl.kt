package fm.ksub.ui.playlists.detail

import fm.ksub.ui.common.UiText

import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.domain.models.Track
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.PlaylistDetailUseCase
import fm.ksub.network.mappers.toTrackItem
import fm.ksub.network.redactCredentials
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

class PlaylistDetailViewModelImpl(
    private val playlistId: String,
    private val playlistDetailUseCase: PlaylistDetailUseCase,
    private val playQueueManager: PlayQueueManager,
    override val onOutput: (PlaylistDetailComponent.Output) -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : PlaylistDetailViewModel() {

    private val viewModelScope = CoroutineScope(ioDispatcher + SupervisorJob())

    private val _state = MutableStateFlow<PlaylistDetailState>(PlaylistDetailState.Initial)
    override val state: StateFlow<PlaylistDetailState> = _state.asStateFlow()

    init {
        loadPlaylist(playlistId)
        observePlaybackState()
    }

    override fun loadPlaylist(playlistId: String) {
        _state.value = PlaylistDetailState.Loading
        viewModelScope.launch {
            playlistDetailUseCase.getPlaylist(playlistId)
                .onSuccess { playlist ->
                    val currentTrackId = playQueueManager.getCurrentTrack()?.id
                    _state.value = PlaylistDetailState.Success(playlist, currentTrackId)
                }
                .onFailure { error ->
                    _state.value = PlaylistDetailState.Error(error.message?.let { UiText.Raw(it.redactCredentials()) })
                }
        }
    }

    override fun playAll() {
        val currentState = _state.value
        if (currentState is PlaylistDetailState.Success) {
            onOutput(PlaylistDetailComponent.Output.OnPlayAllSelected(
                currentState.playlist.tracks.map { it.toTrackItem() }
            ))
        }
    }

    override fun addToQueue() {
        val currentState = _state.value
        if (currentState is PlaylistDetailState.Success) {
            onOutput(PlaylistDetailComponent.Output.OnAddToQueue(
                currentState.playlist.tracks.map { it.toTrackItem() }
            ))
        }
    }

    override fun playTrack(track: Track) {
        val currentState = _state.value
        if (currentState is PlaylistDetailState.Success) {
            val trackItem = track.toTrackItem()
            val allTracks = currentState.playlist.tracks.map { it.toTrackItem() }
            onOutput(PlaylistDetailComponent.Output.OnTrackSelected(trackItem, allTracks))
        }
    }

    override fun retry() {
        loadPlaylist(playlistId)
    }

    private fun observePlaybackState() {
        viewModelScope.launch {
            playQueueManager.queueState.collectLatest { _ ->
                val currentState = _state.value
                if (currentState is PlaylistDetailState.Success) {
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
