package fm.ksub.domain.usecases

import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_fetch_artists
import fm.ksub.ui.common.UiText
import fm.ksub.network.models.subsonic.SearchArtist
import fm.ksub.network.search.SearchApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ArtistListUseCaseImplTest {

    /**
     * Empty-query search3 mock that serves artist pages keyed by `artistOffset` and records every
     * offset requested, so tests can assert paging/resume behaviour and cache reuse.
     */
    private class PagingSearchApi(
        private val pagesByOffset: Map<Int, List<SearchArtist>> = emptyMap(),
        private val shouldFail: Boolean = false
    ) : SearchApi {
        val requestedOffsets = mutableListOf<Int>()

        override suspend fun searchArtists(
            query: String,
            artistCount: Int,
            artistOffset: Int
        ): Result<List<SearchArtist>> {
            requestedOffsets.add(artistOffset)
            return if (shouldFail) Result.failure(Exception("API Error"))
            else Result.success(pagesByOffset[artistOffset] ?: emptyList())
        }

        override suspend fun createCoverArtUrl(coverArtId: String): String =
            "http://example.com/art/$coverArtId"
    }

    private fun artist(n: Int) = SearchArtist(id = "artist$n", name = "Artist $n")

    private fun artists(range: IntRange) = range.map { artist(it) }

    // --- Carousel (bounded) --------------------------------------------------

    @Test
    fun carouselFetchReturnsBoundedPageAndCachesPrefix() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            // A library bigger than the carousel: the server caps at artistCount = 30.
            val api = PagingSearchApi(mapOf(0 to artists(1..30)))
            val useCase = ArtistListUseCaseImpl(api, EntityListCacheImpl())

            useCase.fetchArtists(limit = 30)
            advanceUntilIdle()

            val state = useCase.artistListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(30, state.entities.size)
            assertEquals(listOf(0), api.requestedOffsets)

            // A second carousel load is served from the cached prefix -> no new request.
            useCase.fetchArtists(limit = 30)
            advanceUntilIdle()
            assertEquals(listOf(0), api.requestedOffsets)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fullListResumesFromCarouselPrefix() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            // Carousel caches the first 30; the full list must resume at offset 30, not refetch 0.
            val api = PagingSearchApi(
                mapOf(
                    0 to artists(1..30),
                    30 to artists(31..35) // short page relative to 1000 -> complete
                )
            )
            val useCase = ArtistListUseCaseImpl(api, EntityListCacheImpl())

            useCase.fetchArtists(limit = 30)
            advanceUntilIdle()

            useCase.fetchArtists(limit = 1000)
            advanceUntilIdle()

            val state = useCase.artistListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(35, state.entities.size)
            // Result begins with the cached 30.
            assertEquals("artist1", state.entities.first().id)
            assertEquals("artist35", state.entities.last().id)
            // Never refetched offset 0.
            assertEquals(listOf(0, 30), api.requestedOffsets)
            assertFalse(state.hasMore)
        } finally {
            Dispatchers.resetMain()
        }
    }

    // --- Full list (paged) ---------------------------------------------------

    @Test
    fun fullListSinglePageCompletesAndCaches() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            // Fewer than a full page -> the list is complete after one call.
            val api = PagingSearchApi(mapOf(0 to artists(1..3)))
            val useCase = ArtistListUseCaseImpl(api, EntityListCacheImpl())

            useCase.fetchArtists(limit = 1000)
            advanceUntilIdle()

            val state = useCase.artistListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(3, state.entities.size)
            assertFalse(state.hasMore)
            assertEquals(listOf("artist1", "artist2", "artist3"), useCase.getCachedArtists()?.map { it.id })

            // Second call is a cache hit -> no new request.
            useCase.fetchArtists(limit = 1000)
            advanceUntilIdle()
            assertEquals(listOf(0), api.requestedOffsets)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fullListPagesUntilShortFinalPage() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            // Small page size exercises the same multi-page logic as 1000 without the bulk.
            val api = PagingSearchApi(
                mapOf(
                    0 to artists(1..2), // full page -> hasMore
                    2 to artists(3..3)  // short final page -> complete
                )
            )
            val useCase = ArtistListUseCaseImpl(api, EntityListCacheImpl())

            useCase.fetchArtists(limit = 2)
            advanceUntilIdle()
            val afterFirst = useCase.artistListState.value
            assertTrue(afterFirst is EntityListState.Success)
            assertTrue(afterFirst.hasMore)

            useCase.fetchMoreArtists()
            advanceUntilIdle()

            val state = useCase.artistListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(listOf("artist1", "artist2", "artist3"), state.entities.map { it.id })
            assertFalse(state.hasMore)
            // Offsets advance by page size, not by items returned.
            assertEquals(listOf(0, 2), api.requestedOffsets)
            // Fully paged -> cached complete.
            assertEquals(3, useCase.getCachedArtists()?.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun completeFullListCacheServesCarouselWithoutNetwork() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val api = PagingSearchApi(mapOf(0 to artists(1..3)))
            val useCase = ArtistListUseCaseImpl(api, EntityListCacheImpl())

            // Complete the full list first.
            useCase.fetchArtists(limit = 1000)
            advanceUntilIdle()
            assertEquals(listOf(0), api.requestedOffsets)

            // A carousel request is satisfied by the complete cache -> no new request.
            useCase.fetchArtists(limit = 30)
            advanceUntilIdle()

            val state = useCase.artistListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(listOf(0), api.requestedOffsets)
        } finally {
            Dispatchers.resetMain()
        }
    }

    // --- Mapping & failures --------------------------------------------------

    @Test
    fun coverArtUrlIsBuiltViaSearchApi() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val api = PagingSearchApi(mapOf(0 to listOf(SearchArtist(id = "a1", name = "One", coverArt = "cover1"))))
            val useCase = ArtistListUseCaseImpl(api, EntityListCacheImpl())

            useCase.fetchArtists(limit = 1000)
            advanceUntilIdle()

            val state = useCase.artistListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals("http://example.com/art/cover1", state.entities[0].coverArtUrl)
            assertEquals("One", state.entities[0].name)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun nullCoverArtMapsToNullUrl() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val api = PagingSearchApi(mapOf(0 to listOf(SearchArtist(id = "a1", name = "One", coverArt = null))))
            val useCase = ArtistListUseCaseImpl(api, EntityListCacheImpl())

            useCase.fetchArtists(limit = 1000)
            advanceUntilIdle()

            val state = useCase.artistListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(null, state.entities[0].coverArtUrl)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun failureEmitsErrorWithPrefix() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val api = PagingSearchApi(shouldFail = true)
            val useCase = ArtistListUseCaseImpl(api, EntityListCacheImpl())

            useCase.fetchArtists(limit = 1000)
            advanceUntilIdle()

            val state = useCase.artistListState.value
            assertTrue(state is EntityListState.Error)
            assertEquals(
                UiText.Resource(Res.string.error_fetch_artists, listOf("API Error")),
                state.message
            )
        } finally {
            Dispatchers.resetMain()
        }
    }
}
