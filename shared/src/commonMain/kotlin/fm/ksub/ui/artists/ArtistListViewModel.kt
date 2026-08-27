package fm.ksub.ui.artists

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import fm.ksub.domain.usecases.EntityListState
import fm.ksub.domain.models.Artist
import fm.ksub.domain.usecases.ArtistListUseCase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.component.KoinComponent

class ArtistListViewModel(
    private val artistListUseCase: ArtistListUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main
) : KoinComponent, InstanceKeeper.Instance {

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, exception ->
        exception.printStackTrace()
    }

    private val job = SupervisorJob()
    private val viewModelScope = CoroutineScope(dispatcher + coroutineExceptionHandler + job)

    val state: StateFlow<EntityListState<Artist, Unit>> = artistListUseCase.artistListState

    init {
        loadArtists()
    }

    fun loadArtists() {
        viewModelScope.launch {
            artistListUseCase.fetchArtists(ArtistListUseCase.FULL_LIST_PAGE_SIZE)
        }
    }

    fun refreshArtists() {
        loadArtists()
    }

    fun loadMoreArtists() {
        viewModelScope.launch {
            artistListUseCase.fetchMoreArtists()
        }
    }

    override fun onDestroy() {
        viewModelScope.cancel()
    }
}
