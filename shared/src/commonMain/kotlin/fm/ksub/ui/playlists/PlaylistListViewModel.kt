package fm.ksub.ui.playlists

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import fm.ksub.domain.models.Playlist
import fm.ksub.domain.usecases.EntityListState
import fm.ksub.domain.usecases.PlaylistListUseCase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.component.KoinComponent

class PlaylistListViewModel(
    private val playlistListUseCase: PlaylistListUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main
) : KoinComponent, InstanceKeeper.Instance {

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, exception ->
        exception.printStackTrace()
    }

    private val job = SupervisorJob()
    private val viewModelScope = CoroutineScope(dispatcher + coroutineExceptionHandler + job)

    // The use case now emits the shared EntityListState directly, so re-expose it as-is.
    val state: StateFlow<EntityListState<Playlist, Unit>> = playlistListUseCase.playlistListState

    init {
        loadPlaylists()
    }

    fun loadPlaylists() {
        viewModelScope.launch {
            playlistListUseCase.fetchPlaylists()
        }
    }

    fun refreshPlaylists() {
        loadPlaylists()
    }

    override fun onDestroy() {
        viewModelScope.cancel()
    }
}
