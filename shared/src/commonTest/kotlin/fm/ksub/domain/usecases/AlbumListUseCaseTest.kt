package fm.ksub.domain.usecases

import fm.ksub.domain.models.Album
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.network.album.AlbumApi
import fm.ksub.network.artist.ArtistApi
import fm.ksub.network.models.subsonic.AlbumID3
import fm.ksub.network.models.subsonic.AlbumWithSongsID3
import fm.ksub.network.models.subsonic.ArtistWithAlbumsID3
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Album list migrated onto the shared [PagedListLoader] + [EntityListCache]. The use case is now a
 * thin adapter: it emits the single [EntityListState] and reuses the generic pager/cache, so these
 * tests assert the album-specific wiring (cache key, sort type, artist path) on top of that stack.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AlbumListUseCaseTest {

    private val nameAzKey = "albums_${AlbumSortType.NAME_AZ.apiValue}"

    /**
     * Album API mock that serves pages keyed by `offset` and records every offset requested,
     * so tests can assert pagination behaviour without relying on a `totalCount` field.
     */
    private class PagingAlbumApi(
        private val pagesByOffset: Map<Int, List<AlbumID3>> = emptyMap(),
        private val shouldFail: Boolean = false
    ) : AlbumApi {
        val requestedOffsets = mutableListOf<Int>()

        override suspend fun getAlbum(id: String): Result<AlbumWithSongsID3> =
            Result.failure(Exception("Not implemented"))

        override suspend fun getAlbumList2(
            type: String,
            size: Int,
            offset: Int
        ): Result<List<AlbumID3>> {
            requestedOffsets.add(offset)
            return if (shouldFail) {
                Result.failure(Exception("API Error"))
            } else {
                Result.success(pagesByOffset[offset] ?: emptyList())
            }
        }

        override suspend fun createCoverArtUrl(coverArtId: String): String =
            "http://example.com/art/$coverArtId"

        override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String =
            "http://example.com/stream/$id"
    }

    private fun createMockArtistApi(
        artistWithAlbums: ArtistWithAlbumsID3? = null
    ): ArtistApi = object : ArtistApi {
        override suspend fun getArtist(id: String): Result<ArtistWithAlbumsID3> =
            if (artistWithAlbums != null) Result.success(artistWithAlbums)
            else Result.failure(Exception("Not found"))
        override suspend fun createCoverArtUrl(coverArtId: String): String = ""
    }

    private fun album(id: String) = AlbumID3(id = id, name = "Album $id", artist = "Artist $id")

    private fun useCase(api: AlbumApi, cache: EntityListCache<Album> = EntityListCacheImpl()) =
        AlbumListUseCaseImpl(api, cache, createMockArtistApi())

    @Test
    fun fetchAlbumsSetsHasMoreTrueWhenPageIsFull() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            // A full page (size == limit) implies more may exist.
            val api = PagingAlbumApi(pagesByOffset = mapOf(0 to listOf(album("1"), album("2"))))
            val cache = EntityListCacheImpl<Album>()
            val useCase = useCase(api, cache)

            useCase.fetchAlbums(AlbumSortType.NAME_AZ, limit = 2)
            advanceUntilIdle()

            val state = useCase.albumListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(2, state.entities.size)
            assertTrue(state.hasMore)
            // A partial dataset must not be served as a complete run.
            assertNull(cache.getComplete(nameAzKey))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fetchAlbumsSetsHasMoreFalseAndCachesWhenPageIsPartial() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            // Fewer albums than the limit means the list is complete.
            val api = PagingAlbumApi(pagesByOffset = mapOf(0 to listOf(album("1"))))
            val cache = EntityListCacheImpl<Album>()
            val useCase = useCase(api, cache)

            useCase.fetchAlbums(AlbumSortType.NAME_AZ, limit = 2)
            advanceUntilIdle()

            val state = useCase.albumListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(1, state.entities.size)
            assertFalse(state.hasMore)
            assertEquals(listOf("1"), cache.getComplete(nameAzKey)?.map { it.id })
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fetchMoreAlbumsAppendsNextPageAndAdvancesOffset() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val api = PagingAlbumApi(
                pagesByOffset = mapOf(
                    0 to listOf(album("1"), album("2")), // full page -> hasMore
                    2 to listOf(album("3"))              // partial page -> complete
                )
            )
            val cache = EntityListCacheImpl<Album>()
            val useCase = useCase(api, cache)

            useCase.fetchAlbums(AlbumSortType.NAME_AZ, limit = 2)
            advanceUntilIdle()
            useCase.fetchMoreAlbums()
            advanceUntilIdle()

            val state = useCase.albumListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(listOf("1", "2", "3"), state.entities.map { it.id })
            assertFalse(state.hasMore)
            // offset advances by page size, not by albums returned
            assertEquals(listOf(0, 2), api.requestedOffsets)
            // fully paginated -> cached as complete
            assertEquals(3, cache.getComplete(nameAzKey)?.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fetchMoreAlbumsIsNoOpWhenHasMoreIsFalse() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            // Single partial page -> hasMore is false after the first fetch.
            val api = PagingAlbumApi(pagesByOffset = mapOf(0 to listOf(album("1"))))
            val useCase = useCase(api)

            useCase.fetchAlbums(AlbumSortType.NAME_AZ, limit = 2)
            advanceUntilIdle()
            useCase.fetchMoreAlbums()
            advanceUntilIdle()

            val state = useCase.albumListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(1, state.entities.size)
            // Only the initial offset was ever requested.
            assertEquals(listOf(0), api.requestedOffsets)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fetchAlbumsReturnsCompleteCacheWithoutApiCall() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val api = PagingAlbumApi() // would return empty for any offset
            val cache = EntityListCacheImpl<Album>()
            val useCase = useCase(api, cache)

            // Pre-seed a complete cache entry under the NAME_AZ key.
            cache.store(
                nameAzKey,
                listOf(album("1").toDomainStub(), album("2").toDomainStub()),
                isComplete = true
            )

            useCase.fetchAlbums(AlbumSortType.NAME_AZ, limit = 2)
            advanceUntilIdle()

            val state = useCase.albumListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(2, state.entities.size)
            assertFalse(state.hasMore)
            // Cache hit -> no network request at all.
            assertTrue(api.requestedOffsets.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fetchAlbumsResumesFromIncompletePrefix() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            // An incomplete prefix (e.g. left by the Library carousel) is now *resumed* from,
            // not ignored: the index-aware cache seeds the pager, which fetches from offset 1.
            val api = PagingAlbumApi(pagesByOffset = mapOf(1 to listOf(album("2"))))
            val cache = EntityListCacheImpl<Album>()
            val useCase = useCase(api, cache)

            cache.store(nameAzKey, listOf(album("1").toDomainStub()), isComplete = false)

            useCase.fetchAlbums(AlbumSortType.NAME_AZ, limit = 2)
            advanceUntilIdle()

            val state = useCase.albumListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(listOf("1", "2"), state.entities.map { it.id })
            // Resumed at offset 1 rather than refetching offset 0.
            assertEquals(listOf(1), api.requestedOffsets)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fetchAlbumsEmitsErrorOnApiFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val api = PagingAlbumApi(shouldFail = true)
            val useCase = useCase(api)

            useCase.fetchAlbums(AlbumSortType.NAME_AZ, limit = 2)
            advanceUntilIdle()

            assertTrue(useCase.albumListState.value is EntityListState.Error)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fetchAlbumsByArtistSuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val artistId = "artist1"
            val testArtist = ArtistWithAlbumsID3(
                id = artistId,
                name = "Artist One",
                album = listOf(AlbumID3(id = "album1", name = "Album One", artistId = artistId))
            )
            val useCase = AlbumListUseCaseImpl(
                PagingAlbumApi(),
                EntityListCacheImpl(),
                createMockArtistApi(artistWithAlbums = testArtist)
            )

            useCase.fetchAlbumsByArtist(artistId)
            advanceUntilIdle()

            val state = useCase.albumListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(1, state.entities.size)
            assertEquals("Album One", state.entities[0].name)
            // Non-paged path: complete result, no more to load.
            assertFalse(state.hasMore)
        } finally {
            Dispatchers.resetMain()
        }
    }

    // Minimal domain mapping for pre-seeding the cache in tests.
    private fun AlbumID3.toDomainStub() = Album(
        id = id,
        name = name,
        artist = artist,
        artistId = artistId,
        coverArtUrl = null,
        songCount = songCount ?: 0,
        duration = duration ?: 0,
        created = created,
        year = year,
        genre = genre
    )
}
