package fm.ksub.ui.albums

import fm.ksub.ui.common.UiText

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.domain.usecases.AlbumListUseCase
import fm.ksub.domain.usecases.EntityListState
import fm.ksub.network.redactCredentials
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.component.KoinComponent

class AlbumListViewModel(
    private val albumListUseCase: AlbumListUseCase,
    initialSortType: AlbumSortType,
    private val artistId: String? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main
) : KoinComponent, InstanceKeeper.Instance {

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, exception ->
        exception.printStackTrace()
        _state.value = EntityListState.Error(exception.message?.let { UiText.Raw(it.redactCredentials()) })
    }

    private val job = SupervisorJob()
    private val viewModelScope = CoroutineScope(dispatcher + coroutineExceptionHandler + job)

    private val _state = MutableStateFlow<AlbumListState>(EntityListState.Initial)
    val state: StateFlow<AlbumListState> = _state.asStateFlow()

    private var currentSortType: AlbumSortType = initialSortType

    init {
        observeUseCase()
        loadAlbums(initialSortType)
    }

    private fun observeUseCase() {
        viewModelScope.launch {
            albumListUseCase.albumListState.collect { useCaseState ->
                // The loader emits sortType = null; inject the current sort for the sort chip
                // (meaningless for an artist's albums, so left null there).
                _state.value =
                    if (useCaseState is EntityListState.Success && artistId == null) {
                        useCaseState.copy(sortType = currentSortType)
                    } else {
                        useCaseState
                    }
            }
        }
    }

    fun loadAlbums(sortType: AlbumSortType) {
        currentSortType = sortType
        _state.value = EntityListState.Loading
        viewModelScope.launch {
            if (artistId != null) {
                albumListUseCase.fetchAlbumsByArtist(artistId)
            } else {
                albumListUseCase.fetchAlbums(sortType, limit = 30)
            }
        }
    }

    fun loadMoreAlbums() {
        viewModelScope.launch {
            albumListUseCase.fetchMoreAlbums()
        }
    }

    fun changeSortType(sortType: AlbumSortType) {
        if (artistId == null && currentSortType != sortType) {
            loadAlbums(sortType)
        }
    }

    fun refreshAlbums() {
        loadAlbums(currentSortType)
    }

    override fun onDestroy() {
        viewModelScope.cancel()
    }
}
