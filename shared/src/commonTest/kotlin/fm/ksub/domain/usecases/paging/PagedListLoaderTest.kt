package fm.ksub.domain.usecases.paging

import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_fetch_albums
import fm.ksub.ui.common.UiText
import fm.ksub.domain.usecases.EntityListCacheImpl
import fm.ksub.domain.usecases.EntityListState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The orchestrator both use cases share. It owns the StateFlow<EntityListState>, resumes
 * from the cache, and funnels fetch -> store -> emit. Emits sortType = null (VMs inject it).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PagedListLoaderTest {

    private class RecordingFetch(
        private val pagesByOffset: Map<Int, List<String>> = emptyMap(),
        private val shouldFail: Boolean = false
    ) {
        val requested = mutableListOf<Int>()

        val fetch: suspend (Int, Int) -> Result<List<String>> = { offset, _ ->
            requested.add(offset)
            if (shouldFail) Result.failure(Exception("API Error"))
            else Result.success(pagesByOffset[offset] ?: emptyList())
        }
    }

    private fun loader(cache: EntityListCacheImpl<String> = EntityListCacheImpl()) =
        PagedListLoader(cache, errorTemplate = Res.string.error_fetch_albums) to cache

    @Test
    fun loadServesFromCoveringPrefixWithoutFetching() = runTest {
        val (loader, cache) = loader()
        cache.store("k", listOf("a", "b"), isComplete = true)
        val fetch = RecordingFetch()

        loader.load("k", pageSize = 2, fetchPage = fetch.fetch)

        val state = loader.state.value
        assertTrue(state is EntityListState.Success)
        assertEquals(listOf("a", "b"), state.entities)
        assertFalse(state.hasMore)
        // Cache hit -> no network at all.
        assertTrue(fetch.requested.isEmpty())
    }

    @Test
    fun loadOnMissFetchesStoresAndEmitsSuccess() = runTest {
        val (loader, cache) = loader()
        val fetch = RecordingFetch(mapOf(0 to listOf("a"))) // short page -> complete

        loader.load("k", pageSize = 2, fetchPage = fetch.fetch)

        val state = loader.state.value
        assertTrue(state is EntityListState.Success)
        assertEquals(listOf("a"), state.entities)
        assertFalse(state.hasMore)
        assertEquals(listOf(0), fetch.requested)
        // Complete run is cached.
        assertEquals(listOf("a"), cache.getComplete("k"))
    }

    @Test
    fun loadEmitsHasMoreWhenPageIsFull() = runTest {
        val (loader, _) = loader()
        val fetch = RecordingFetch(mapOf(0 to listOf("a", "b"))) // full page

        loader.load("k", pageSize = 2, fetchPage = fetch.fetch)

        val state = loader.state.value
        assertTrue(state is EntityListState.Success)
        assertTrue(state.hasMore)
    }

    @Test
    fun loadMoreTogglesIsLoadingMoreThenAppends() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val (loader, _) = loader()
            val gate = CompletableDeferred<Unit>()
            val fetch: suspend (Int, Int) -> Result<List<String>> = { offset, _ ->
                if (offset == 0) {
                    Result.success(listOf("a", "b")) // full first page
                } else {
                    gate.await()
                    Result.success(listOf("c"))       // short final page
                }
            }

            loader.load("k", pageSize = 2, fetchPage = fetch)
            advanceUntilIdle()
            assertTrue((loader.state.value as EntityListState.Success).hasMore)

            launch { loader.loadMore() }
            advanceUntilIdle()

            // Mid-flight: existing items retained, spinner shown, still more to load.
            val loading = loader.state.value
            assertTrue(loading is EntityListState.Success)
            assertEquals(listOf("a", "b"), loading.entities)
            assertTrue(loading.isLoadingMore)
            assertTrue(loading.hasMore)

            gate.complete(Unit)
            advanceUntilIdle()

            val done = loader.state.value
            assertTrue(done is EntityListState.Success)
            assertEquals(listOf("a", "b", "c"), done.entities)
            assertFalse(done.isLoadingMore)
            assertFalse(done.hasMore)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun loadMoreIsNoOpWhenHasMoreIsFalse() = runTest {
        val (loader, _) = loader()
        val fetch = RecordingFetch(mapOf(0 to listOf("a"))) // short -> complete

        loader.load("k", pageSize = 2, fetchPage = fetch.fetch)
        loader.loadMore()

        // Only the initial offset was ever requested.
        assertEquals(listOf(0), fetch.requested)
    }

    @Test
    fun loadMoreIsNoOpBeforeAnyLoad() = runTest {
        val (loader, _) = loader()

        loader.loadMore()

        assertTrue(loader.state.value is EntityListState.Initial)
    }

    @Test
    fun setCompleteEmitsCompleteSuccessAndCaches() = runTest {
        val (loader, cache) = loader()

        loader.setComplete("k", listOf("a", "b", "c"))

        val state = loader.state.value
        assertTrue(state is EntityListState.Success)
        assertEquals(listOf("a", "b", "c"), state.entities)
        assertFalse(state.hasMore)
        assertEquals(listOf("a", "b", "c"), cache.getComplete("k"))
    }

    @Test
    fun setCompleteWithNullKeyDoesNotCache() = runTest {
        val (loader, cache) = loader()

        loader.setComplete(null, listOf("a"))

        assertTrue(loader.state.value is EntityListState.Success)
        assertTrue(cache.getPrefix("k") == null)
    }

    @Test
    fun cachedCompleteReadsThroughToCache() = runTest {
        val (loader, cache) = loader()
        cache.store("k", listOf("a"), isComplete = true)

        assertEquals(listOf("a"), loader.cachedComplete("k"))
    }

    @Test
    fun failurePathEmitsErrorWithPrefix() = runTest {
        val (loader, _) = loader()
        val fetch = RecordingFetch(shouldFail = true)

        loader.load("k", pageSize = 2, fetchPage = fetch.fetch)

        val state = loader.state.value
        assertTrue(state is EntityListState.Error)
        assertEquals(UiText.Resource(Res.string.error_fetch_albums, listOf("API Error")), state.message)
    }

    /**
     * The shared error path behind the album, artist and playlist lists. Ktor puts the full
     * request URL — carrying `p=enc:<hex>`, the user's plaintext password — in the exception
     * message, and this template renders straight into an on-screen error banner.
     */
    @Test
    fun failurePathDoesNotRenderCredentialsFromTheRequestUrl() = runTest {
        val (loader, _) = loader()
        val credentialedMessage = "Client request(GET http://host/rest/getAlbumList2.view" +
            "?u=dan&p=enc:6d79736563726574&v=1.16.1&c=KSub&f=json) invalid: 401 Unauthorized"
        val fetch: suspend (Int, Int) -> Result<List<String>> = { _, _ ->
            Result.failure(Exception(credentialedMessage))
        }

        loader.load("k", pageSize = 2, fetchPage = fetch)

        val state = loader.state.value
        assertTrue(state is EntityListState.Error)
        val arg = (state.message as UiText.Resource).args.single() as String
        assertFalse(
            arg.contains("6d79736563726574"),
            "A failed list fetch must not print the user's password into the error banner"
        )
        assertTrue(arg.contains("p=REDACTED"), "The password parameter should be redacted, not dropped")
        assertTrue(arg.contains("401 Unauthorized"), "The diagnostic part of the message must survive")
    }
}
