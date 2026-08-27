package fm.ksub.domain.usecases.paging

import fm.ksub.domain.usecases.EntityListCache
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The generic offset pager. Offsets advance by the actual page size, so mixed page sizes
 * (carousel 30 vs list 1000) compose, and a pager can resume from a cached prefix seed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OffsetPagerTest {

    /** Records every (offset, limit) requested and serves pages keyed by offset. */
    private class RecordingFetch(
        private val pagesByOffset: Map<Int, List<String>> = emptyMap(),
        private val shouldFail: Boolean = false
    ) {
        val requested = mutableListOf<Pair<Int, Int>>()

        val fetch: suspend (Int, Int) -> Result<List<String>> = { offset, limit ->
            requested.add(offset to limit)
            if (shouldFail) Result.failure(Exception("API Error"))
            else Result.success(pagesByOffset[offset] ?: emptyList())
        }
    }

    @Test
    fun loadNextWithoutSeedPagesFromOffsetZeroAndAppends() = runTest {
        val fetch = RecordingFetch(mapOf(0 to listOf("a", "b")))
        val pager = OffsetPager(pageSize = 2, fetchPage = fetch.fetch)

        val result = pager.loadNext()

        assertTrue(result?.isSuccess == true)
        assertEquals(listOf("a", "b"), pager.accumulated)
        assertEquals(listOf(0 to 2), fetch.requested)
    }

    @Test
    fun aFullPageLeavesMoreToLoad() = runTest {
        val fetch = RecordingFetch(mapOf(0 to listOf("a", "b")))
        val pager = OffsetPager(pageSize = 2, fetchPage = fetch.fetch)

        pager.loadNext()

        assertFalse(pager.isComplete)
        assertTrue(pager.hasMore)
    }

    @Test
    fun aShortPageMarksComplete() = runTest {
        val fetch = RecordingFetch(mapOf(0 to listOf("a")))
        val pager = OffsetPager(pageSize = 2, fetchPage = fetch.fetch)

        pager.loadNext()

        assertTrue(pager.isComplete)
        assertFalse(pager.hasMore)
    }

    @Test
    fun offsetAdvancesByActualPageSizeAcrossCalls() = runTest {
        val fetch = RecordingFetch(
            mapOf(
                0 to listOf("a", "b"), // full page
                2 to listOf("c")       // short final page
            )
        )
        val pager = OffsetPager(pageSize = 2, fetchPage = fetch.fetch)

        pager.loadNext()
        pager.loadNext()

        assertEquals(listOf("a", "b", "c"), pager.accumulated)
        assertEquals(listOf(0 to 2, 2 to 2), fetch.requested)
        assertTrue(pager.isComplete)
    }

    @Test
    fun loadNextWhenCompleteReturnsNullAndDoesNotFetch() = runTest {
        val fetch = RecordingFetch(mapOf(0 to listOf("a")))
        val pager = OffsetPager(pageSize = 2, fetchPage = fetch.fetch)

        pager.loadNext() // short page -> complete
        val second = pager.loadNext()

        assertNull(second)
        // Only the first fetch happened.
        assertEquals(listOf(0 to 2), fetch.requested)
    }

    @Test
    fun seedMakesSatisfiesTrueWhenItCoversTheCount() {
        val seed = EntityListCache.Prefix(listOf("a", "b", "c"), isComplete = false)
        val pager = OffsetPager(pageSize = 1000, seed = seed) { _, _ -> Result.success(emptyList()) }

        assertTrue(pager.satisfies(3))
        assertTrue(pager.satisfies(2))
        assertFalse(pager.satisfies(4))
    }

    @Test
    fun completeSeedSatisfiesAnyCount() {
        val seed = EntityListCache.Prefix(listOf("a"), isComplete = true)
        val pager = OffsetPager(pageSize = 30, seed = seed) { _, _ -> Result.success(emptyList()) }

        assertTrue(pager.satisfies(1000))
        assertFalse(pager.hasMore)
    }

    @Test
    fun loadNextAfterSeedResumesFromSeedSizeAndComposesAcrossPageSizes() = runTest {
        // A carousel cached 3 items (page size 30, incomplete). The full list resumes at
        // page size 1000, so the next fetch must start at offset 3, not 0.
        val fetch = RecordingFetch(mapOf(3 to listOf("d", "e")))
        val seed = EntityListCache.Prefix(listOf("a", "b", "c"), isComplete = false)
        val pager = OffsetPager(pageSize = 1000, seed = seed, fetchPage = fetch.fetch)

        val result = pager.loadNext()

        assertTrue(result?.isSuccess == true)
        assertEquals(listOf("a", "b", "c", "d", "e"), pager.accumulated)
        assertEquals(listOf(3 to 1000), fetch.requested)
        // Short page relative to 1000 -> complete.
        assertTrue(pager.isComplete)
    }

    @Test
    fun identityDropsDuplicatesWithinAPageButOffsetAdvancesByRawPageSize() = runTest {
        // A single page holds a duplicate id ("a"). Dedup collapses it, yet the server offset
        // must still advance by the full page size so the next request continues correctly.
        val fetch = RecordingFetch(mapOf(0 to listOf("a", "b", "a")))
        val pager = OffsetPager(pageSize = 3, identity = { it }, fetchPage = fetch.fetch)

        pager.loadNext()

        assertEquals(listOf("a", "b"), pager.accumulated)
        assertEquals(listOf(0 to 3), fetch.requested)
        // 3 rows returned for a page size of 3 -> not complete, regardless of dedup.
        assertFalse(pager.isComplete)
    }

    @Test
    fun identityDropsDuplicatesRepeatedAcrossPageBoundaries() = runTest {
        // "b" appears at the end of page one and the start of page two.
        val fetch = RecordingFetch(
            mapOf(
                0 to listOf("a", "b"),
                2 to listOf("b", "c")
            )
        )
        val pager = OffsetPager(pageSize = 2, identity = { it }, fetchPage = fetch.fetch)

        pager.loadNext()
        pager.loadNext()

        assertEquals(listOf("a", "b", "c"), pager.accumulated)
        assertEquals(listOf(0 to 2, 2 to 2), fetch.requested)
    }

    @Test
    fun identityDedupsTheSeedPrefix() {
        val seed = EntityListCache.Prefix(listOf("a", "b", "a"), isComplete = false)
        val pager = OffsetPager(pageSize = 30, seed = seed, identity = { it }) { _, _ ->
            Result.success(emptyList())
        }

        assertEquals(listOf("a", "b"), pager.accumulated)
    }

    @Test
    fun failurePropagatesAndLeavesStateUnchanged() = runTest {
        val fetch = RecordingFetch(shouldFail = true)
        val pager = OffsetPager(pageSize = 2, fetchPage = fetch.fetch)

        val result = pager.loadNext()

        assertTrue(result?.isFailure == true)
        assertTrue(pager.accumulated.isEmpty())
        assertFalse(pager.isComplete)
        // Still has more to try (the failed page was not consumed).
        assertTrue(pager.hasMore)
    }
}
