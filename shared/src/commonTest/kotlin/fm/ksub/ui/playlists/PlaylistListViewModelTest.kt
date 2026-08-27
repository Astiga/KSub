package fm.ksub.ui.playlists

import fm.ksub.ui.common.UiText

import fm.ksub.domain.models.Playlist
import fm.ksub.domain.usecases.EntityListState
import fm.ksub.domain.usecases.PlaylistListUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.*
import kotlin.test.*

/**
 * After Phase 6 the playlist use case emits the shared [EntityListState], so the ViewModel simply
 * re-exposes it (no per-entity mapping). Loading is driven by the use case rather than set
 * synchronously by the ViewModel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistListViewModelTest {

    private lateinit var mockUseCase: MockPlaylistListUseCase
    private lateinit var viewModel: PlaylistListViewModel
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(dispatcher = testDispatcher)
        mockUseCase = MockPlaylistListUseCase()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialLoadTriggersFetchAndLoading() = runTest {
        viewModel = PlaylistListViewModel(mockUseCase, dispatcher = testDispatcher)
        advanceUntilIdle()

        assertEquals(1, mockUseCase.fetchCount)
        assertTrue(viewModel.state.value is EntityListState.Loading)
    }

    @Test
    fun testSuccessStateIsExposed() = runTest {
        val testPlaylists = listOf(
            Playlist(id = "1", name = "My Playlist", songCount = 10, duration = 2700)
        )

        viewModel = PlaylistListViewModel(mockUseCase, dispatcher = testDispatcher)
        advanceUntilIdle()

        mockUseCase.emit(EntityListState.Success(testPlaylists))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Success<*, *>)
        assertEquals(testPlaylists, (state as EntityListState.Success<Playlist, Unit>).entities)
    }

    @Test
    fun testErrorStateIsExposed() = runTest {
        viewModel = PlaylistListViewModel(mockUseCase, dispatcher = testDispatcher)
        advanceUntilIdle()

        val errorMessage = "Failed to fetch playlists"
        mockUseCase.emit(EntityListState.Error(UiText.Raw(errorMessage)))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Error)
        assertEquals(UiText.Raw(errorMessage), (state as EntityListState.Error).message)
    }

    @Test
    fun testRefreshPlaylistsTriggersReload() = runTest {
        viewModel = PlaylistListViewModel(mockUseCase, dispatcher = testDispatcher)
        advanceUntilIdle()

        mockUseCase.emit(EntityListState.Success(emptyList()))
        advanceUntilIdle()

        viewModel.refreshPlaylists()
        advanceUntilIdle()

        assertEquals(2, mockUseCase.fetchCount)
        assertTrue(viewModel.state.value is EntityListState.Loading)
    }
}

private class MockPlaylistListUseCase : PlaylistListUseCase {
    private val _playlistListState = MutableStateFlow<EntityListState<Playlist, Unit>>(EntityListState.Initial)
    override val playlistListState: StateFlow<EntityListState<Playlist, Unit>> = _playlistListState

    var fetchCount = 0

    fun emit(state: EntityListState<Playlist, Unit>) {
        _playlistListState.value = state
    }

    override suspend fun fetchPlaylists() {
        fetchCount++
        _playlistListState.value = EntityListState.Loading
    }
}
