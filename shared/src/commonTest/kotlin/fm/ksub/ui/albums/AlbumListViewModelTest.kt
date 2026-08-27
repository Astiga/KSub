package fm.ksub.ui.albums

import fm.ksub.ui.common.UiText

import fm.ksub.domain.models.Album
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.domain.usecases.AlbumListUseCase
import fm.ksub.domain.usecases.EntityListState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.*
import kotlin.test.*

/**
 * After Phase 6 the album use case emits the shared [EntityListState] directly (sortType = null).
 * The ViewModel's only remaining per-entity job is to inject the current sort type for the sort
 * chip, which these tests exercise alongside the paging pass-through.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AlbumListViewModelTest {

    private lateinit var mockUseCase: MockAlbumListUseCase
    private lateinit var viewModel: AlbumListViewModel
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(dispatcher = testDispatcher)
        mockUseCase = MockAlbumListUseCase()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun album(id: String) = Album(
        id = id, name = "Album $id", artist = "Artist $id", artistId = id,
        coverArtUrl = "url$id", songCount = 10, duration = 3600,
        created = "2023-01-01", year = 2023, genre = "Rock"
    )

    @Test
    fun testInitialStateIsLoadingWhenInitialized() = runTest {
        viewModel = AlbumListViewModel(mockUseCase, AlbumSortType.NAME_AZ, dispatcher = testDispatcher)

        // When initialized, the ViewModel triggers fetchAlbums and reflects loading.
        assertTrue(viewModel.state.value is EntityListState.Loading)
    }

    @Test
    fun testLoadAlbumsSuccessInjectsSortType() = runTest {
        val testAlbums = listOf(album("1"))

        viewModel = AlbumListViewModel(mockUseCase, AlbumSortType.NAME_AZ, dispatcher = testDispatcher)
        advanceUntilIdle()

        // Loader emits sortType = null; the VM injects the current sort.
        mockUseCase.emit(EntityListState.Success(testAlbums))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Success<*, *>)
        assertEquals(testAlbums, (state as EntityListState.Success<Album, AlbumSortType>).entities)
        assertEquals(AlbumSortType.NAME_AZ, state.sortType)
    }

    @Test
    fun testLoadAlbumsError() = runTest {
        viewModel = AlbumListViewModel(mockUseCase, AlbumSortType.NAME_AZ, dispatcher = testDispatcher)
        advanceUntilIdle()

        val errorMessage = "Error fetching albums"
        mockUseCase.emit(EntityListState.Error(UiText.Raw(errorMessage)))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Error)
        assertEquals(UiText.Raw(errorMessage), (state as EntityListState.Error).message)
    }

    @Test
    fun testChangeSortType() = runTest {
        viewModel = AlbumListViewModel(mockUseCase, AlbumSortType.RECENTLY_ADDED, dispatcher = testDispatcher)
        advanceUntilIdle()

        viewModel.changeSortType(AlbumSortType.NAME_AZ)
        advanceUntilIdle()

        assertEquals(AlbumSortType.NAME_AZ, mockUseCase.lastSortType)
        mockUseCase.emit(EntityListState.Success(emptyList()))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Success<*, *>)
        assertEquals(AlbumSortType.NAME_AZ, (state as EntityListState.Success<Album, AlbumSortType>).sortType)
    }

    @Test
    fun testLoadAlbumsRequestsPageSizeOfThirty() = runTest {
        viewModel = AlbumListViewModel(mockUseCase, AlbumSortType.NAME_AZ, dispatcher = testDispatcher)
        advanceUntilIdle()

        assertEquals(30, mockUseCase.lastLimit)
    }

    @Test
    fun testLoadingMoreSurfacesIsLoadingMoreWithSortInjected() = runTest {
        val testAlbums = listOf(album("1"))
        viewModel = AlbumListViewModel(mockUseCase, AlbumSortType.NAME_AZ, dispatcher = testDispatcher)
        advanceUntilIdle()

        // The loader now emits the loading-more state directly as Success(isLoadingMore = true).
        mockUseCase.emit(EntityListState.Success(testAlbums, hasMore = true, isLoadingMore = true))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Success<*, *>)
        state as EntityListState.Success<Album, AlbumSortType>
        assertEquals(testAlbums, state.entities)
        assertTrue(state.isLoadingMore)
        assertTrue(state.hasMore)
        assertEquals(AlbumSortType.NAME_AZ, state.sortType)
    }

    @Test
    fun testSuccessWithHasMoreMapsThrough() = runTest {
        val testAlbums = listOf(album("1"))
        viewModel = AlbumListViewModel(mockUseCase, AlbumSortType.NAME_AZ, dispatcher = testDispatcher)
        advanceUntilIdle()

        mockUseCase.emit(EntityListState.Success(testAlbums, hasMore = true))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Success<*, *>)
        state as EntityListState.Success<Album, AlbumSortType>
        assertTrue(state.hasMore)
        assertFalse(state.isLoadingMore)
    }

    @Test
    fun testArtistAlbumsDoNotInjectSortType() = runTest {
        val testAlbums = listOf(album("1"))
        viewModel = AlbumListViewModel(
            mockUseCase, AlbumSortType.NAME_AZ, artistId = "artist1", dispatcher = testDispatcher
        )
        advanceUntilIdle()

        mockUseCase.emit(EntityListState.Success(testAlbums))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Success<*, *>)
        // The sort chip is meaningless for an artist's albums, so no sort is injected.
        assertNull((state as EntityListState.Success<Album, AlbumSortType>).sortType)
    }

    @Test
    fun testLoadMoreAlbumsDelegatesToUseCase() = runTest {
        viewModel = AlbumListViewModel(mockUseCase, AlbumSortType.NAME_AZ, dispatcher = testDispatcher)
        advanceUntilIdle()

        viewModel.loadMoreAlbums()
        advanceUntilIdle()

        assertEquals(1, mockUseCase.fetchMoreCount)
    }

    class MockAlbumListUseCase : AlbumListUseCase {
        private val _state = MutableStateFlow<EntityListState<Album, AlbumSortType>>(EntityListState.Initial)
        override val albumListState: StateFlow<EntityListState<Album, AlbumSortType>> = _state

        var lastSortType: AlbumSortType? = null
        var lastLimit: Int? = null
        var fetchCount = 0
        var fetchMoreCount = 0

        override suspend fun fetchAlbums(sortType: AlbumSortType, limit: Int) {
            lastSortType = sortType
            lastLimit = limit
            fetchCount++
            _state.value = EntityListState.Loading
        }

        override suspend fun fetchMoreAlbums() {
            fetchMoreCount++
        }

        override suspend fun fetchAlbumsByArtist(artistId: String) {
            _state.value = EntityListState.Loading
        }

        fun emit(state: EntityListState<Album, AlbumSortType>) {
            _state.value = state
        }
    }
}
