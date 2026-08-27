package fm.ksub.ui.artists

import fm.ksub.ui.common.UiText

import fm.ksub.domain.models.Artist
import fm.ksub.domain.usecases.ArtistListUseCase
import fm.ksub.domain.usecases.EntityListState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ArtistListViewModelTest {

    private lateinit var mockUseCase: MockArtistListUseCase
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockUseCase = MockArtistListUseCase()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun artist(id: String) = Artist(id = id, name = "Artist $id")

    @Test
    fun initialLoadRequestsFullPageSize() = runTest {
        ArtistListViewModel(mockUseCase, dispatcher = testDispatcher)
        advanceUntilIdle()

        assertEquals(1, mockUseCase.fetchCount)
        assertEquals(ArtistListUseCase.FULL_LIST_PAGE_SIZE, mockUseCase.lastLimit)
    }

    @Test
    fun useCaseSuccessIsExposedThroughState() = runTest {
        val viewModel = ArtistListViewModel(mockUseCase, dispatcher = testDispatcher)
        advanceUntilIdle()

        val artists = listOf(artist("1"), artist("2"))
        mockUseCase.emit(EntityListState.Success(artists))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Success)
        assertEquals(artists, state.entities)
    }

    @Test
    fun loadMoreArtistsTogglesIsLoadingMoreThenAppends() = runTest {
        val viewModel = ArtistListViewModel(mockUseCase, dispatcher = testDispatcher)
        advanceUntilIdle()

        // Loading-more state surfaces the spinner while keeping current rows.
        val page1 = listOf(artist("1"), artist("2"))
        mockUseCase.emit(EntityListState.Success(page1, hasMore = true, isLoadingMore = true))
        advanceUntilIdle()

        var state = viewModel.state.value
        assertTrue(state is EntityListState.Success)
        assertTrue(state.isLoadingMore)

        // Next page appended, spinner cleared.
        mockUseCase.emit(EntityListState.Success(page1 + artist("3"), hasMore = false))
        advanceUntilIdle()

        state = viewModel.state.value
        assertTrue(state is EntityListState.Success)
        assertEquals(listOf("1", "2", "3"), state.entities.map { it.id })
        assertEquals(false, state.hasMore)
    }

    @Test
    fun loadMoreArtistsDelegatesToUseCase() = runTest {
        val viewModel = ArtistListViewModel(mockUseCase, dispatcher = testDispatcher)
        advanceUntilIdle()

        viewModel.loadMoreArtists()
        advanceUntilIdle()

        assertEquals(1, mockUseCase.fetchMoreCount)
    }

    @Test
    fun errorIsExposedThroughState() = runTest {
        val viewModel = ArtistListViewModel(mockUseCase, dispatcher = testDispatcher)
        advanceUntilIdle()

        mockUseCase.emit(EntityListState.Error(UiText.Raw("boom")))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is EntityListState.Error)
        assertEquals(UiText.Raw("boom"), state.message)
    }

    private class MockArtistListUseCase : ArtistListUseCase {
        private val _state = MutableStateFlow<EntityListState<Artist, Unit>>(EntityListState.Initial)
        override val artistListState: StateFlow<EntityListState<Artist, Unit>> = _state

        var lastLimit: Int? = null
        var fetchCount = 0
        var fetchMoreCount = 0

        override suspend fun fetchArtists(limit: Int) {
            lastLimit = limit
            fetchCount++
            _state.value = EntityListState.Loading
        }

        override suspend fun fetchMoreArtists() {
            fetchMoreCount++
        }

        override fun getCachedArtists(): List<Artist>? = null

        fun emit(state: EntityListState<Artist, Unit>) {
            _state.value = state
        }
    }
}
