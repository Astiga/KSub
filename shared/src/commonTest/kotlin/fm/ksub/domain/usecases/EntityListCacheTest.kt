package fm.ksub.domain.usecases

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The generic, ordering-keyed, index-aware cache. It holds the longest contiguous prefix
 * (from offset 0) seen so far under each key, plus whether that run is complete. Stores
 * extend the prefix; they never shrink it.
 */
class EntityListCacheTest {

    private fun cache() = EntityListCacheImpl<String>()

    @Test
    fun storeThenGetPrefixRoundTrips() {
        val cache = cache()
        cache.store("artists_az", listOf("a", "b", "c"), isComplete = false)

        val prefix = cache.getPrefix("artists_az")
        assertEquals(listOf("a", "b", "c"), prefix?.items)
        assertEquals(false, prefix?.isComplete)
    }

    @Test
    fun getPrefixReturnsNullForUnknownKey() {
        assertNull(cache().getPrefix("missing"))
    }

    @Test
    fun shorterStoreDoesNotShrinkLongerPrefix() {
        val cache = cache()
        // A long prefix (e.g. the full list paged to 1000) is cached first...
        cache.store("artists_az", listOf("a", "b", "c", "d"), isComplete = false)
        // ...then a shorter bounded fetch (e.g. the carousel's 30) stores its prefix.
        cache.store("artists_az", listOf("a", "b"), isComplete = false)

        assertEquals(listOf("a", "b", "c", "d"), cache.getPrefix("artists_az")?.items)
    }

    @Test
    fun longerStoreExtendsShorterPrefix() {
        val cache = cache()
        cache.store("artists_az", listOf("a", "b"), isComplete = false)
        cache.store("artists_az", listOf("a", "b", "c", "d"), isComplete = false)

        assertEquals(listOf("a", "b", "c", "d"), cache.getPrefix("artists_az")?.items)
    }

    @Test
    fun isCompleteIsOredAcrossStores() {
        val cache = cache()
        // A store that marks the run complete...
        cache.store("artists_az", listOf("a", "b", "c"), isComplete = true)
        // ...must not be undone by a later, shorter incomplete store.
        cache.store("artists_az", listOf("a", "b"), isComplete = false)

        val prefix = cache.getPrefix("artists_az")
        assertEquals(true, prefix?.isComplete)
        // The longer complete run is preserved.
        assertEquals(listOf("a", "b", "c"), prefix?.items)
    }

    @Test
    fun getCompleteWithholdsIncompleteRuns() {
        val cache = cache()
        cache.store("artists_az", listOf("a", "b"), isComplete = false)

        assertNull(cache.getComplete("artists_az"))
    }

    @Test
    fun getCompleteReturnsRunWhenComplete() {
        val cache = cache()
        cache.store("artists_az", listOf("a", "b"), isComplete = true)

        assertEquals(listOf("a", "b"), cache.getComplete("artists_az"))
    }

    @Test
    fun clearCacheRemovesEverything() {
        val cache = cache()
        cache.store("artists_az", listOf("a"), isComplete = true)

        cache.clearCache()

        assertNull(cache.getPrefix("artists_az"))
        assertNull(cache.getComplete("artists_az"))
    }

    @Test
    fun keysAreIndependent() {
        val cache = cache()
        cache.store("artists_az", listOf("a", "b"), isComplete = true)
        cache.store("albums_alphabeticalByName", listOf("x"), isComplete = false)

        assertEquals(listOf("a", "b"), cache.getPrefix("artists_az")?.items)
        assertEquals(listOf("x"), cache.getPrefix("albums_alphabeticalByName")?.items)
        assertTrue(cache.getComplete("albums_alphabeticalByName") == null)
    }
}
