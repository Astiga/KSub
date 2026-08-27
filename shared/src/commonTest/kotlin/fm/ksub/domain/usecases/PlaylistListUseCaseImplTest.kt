package fm.ksub.domain.usecases

import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_fetch_playlists
import fm.ksub.ui.common.UiText
import fm.ksub.domain.models.Playlist
import fm.ksub.network.models.subsonic.PlaylistEntry
import fm.ksub.network.models.subsonic.PlaylistWithEntries
import fm.ksub.network.playlist.PlaylistApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Playlists migrated onto the shared cache/state via the loader's non-paged (complete-in-one)
 * path. They are not paged, so these tests assert the same observable contract as before, now
 * expressed through the single [EntityListState].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistListUseCaseImplTest {

    private fun createMockPlaylistApi(
        playlistsToReturn: List<PlaylistEntry> = emptyList(),
        shouldFail: Boolean = false
    ): PlaylistApi {
        return object : PlaylistApi {
            override suspend fun getPlaylists(): Result<List<PlaylistEntry>> {
                return if (shouldFail) {
                    Result.failure(Exception("API Error"))
                } else {
                    Result.success(playlistsToReturn)
                }
            }

            override suspend fun getPlaylist(id: String): Result<PlaylistWithEntries> =
                Result.failure(Exception("Not implemented"))

            override suspend fun createCoverArtUrl(coverArtId: String): String {
                return "http://example.com/art/$coverArtId"
            }
        }
    }

    private fun useCase(
        api: PlaylistApi,
        cache: EntityListCache<Playlist> = EntityListCacheImpl()
    ) = PlaylistListUseCaseImpl(api, cache)

    @Test
    fun testFetchPlaylistsTransitionsFromInitialToSuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val useCase = useCase(createMockPlaylistApi())

            assertTrue(useCase.playlistListState.value is EntityListState.Initial)

            useCase.fetchPlaylists()
            advanceUntilIdle()

            assertTrue(useCase.playlistListState.value is EntityListState.Success)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testFetchPlaylistsMapsCorrectly() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val testPlaylists = listOf(
                PlaylistEntry(id = "playlist1", name = "My Playlist", coverArt = "cover1", songCount = 10),
                PlaylistEntry(id = "playlist2", name = "Another Playlist", coverArt = null, songCount = 5)
            )

            val useCase = useCase(createMockPlaylistApi(playlistsToReturn = testPlaylists))

            useCase.fetchPlaylists()
            advanceUntilIdle()

            val state = useCase.playlistListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(2, state.entities.size)
            // After sorting: "Another Playlist" comes before "My Playlist"
            assertEquals("Another Playlist", state.entities[0].name)
            assertEquals("My Playlist", state.entities[1].name)
            assertEquals("http://example.com/art/cover1", state.entities[1].coverArtUrl)
            assertEquals(null, state.entities[0].coverArtUrl)
            // Non-paged: nothing more to load.
            assertEquals(false, state.hasMore)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testFetchPlaylistsSortedAlphabetically() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val testPlaylists = listOf(
                PlaylistEntry(id = "p3", name = "Zebra Mix"),
                PlaylistEntry(id = "p1", name = "alpha Vibes"),
                PlaylistEntry(id = "p2", name = "Best Of")
            )

            val useCase = useCase(createMockPlaylistApi(playlistsToReturn = testPlaylists))

            useCase.fetchPlaylists()
            advanceUntilIdle()

            val state = useCase.playlistListState.value
            assertTrue(state is EntityListState.Success)
            assertEquals(3, state.entities.size)
            assertEquals("alpha Vibes", state.entities[0].name)
            assertEquals("Best Of", state.entities[1].name)
            assertEquals("Zebra Mix", state.entities[2].name)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testFetchPlaylistsCacheFirst() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val testPlaylists = listOf(PlaylistEntry(id = "playlist1", name = "Cached Playlist"))

            var apiCallCount = 0
            val mockApi = object : PlaylistApi {
                override suspend fun getPlaylists(): Result<List<PlaylistEntry>> {
                    apiCallCount++
                    return Result.success(testPlaylists)
                }

                override suspend fun getPlaylist(id: String): Result<PlaylistWithEntries> =
                    Result.failure(Exception("Not implemented"))

                override suspend fun createCoverArtUrl(coverArtId: String): String =
                    "http://example.com/art/$coverArtId"
            }

            val useCase = useCase(mockApi)

            // First fetch - should call API
            useCase.fetchPlaylists()
            advanceUntilIdle()
            assertEquals(1, apiCallCount)

            // Second fetch - should use cache and NOT call API
            useCase.fetchPlaylists()
            advanceUntilIdle()
            assertEquals(1, apiCallCount)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testFetchPlaylistsErrorState() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val useCase = useCase(createMockPlaylistApi(shouldFail = true))

            useCase.fetchPlaylists()
            advanceUntilIdle()

            val state = useCase.playlistListState.value
            assertTrue(state is EntityListState.Error)
            assertEquals(
                UiText.Resource(Res.string.error_fetch_playlists, listOf("API Error")),
                state.message
            )
        } finally {
            Dispatchers.resetMain()
        }
    }
}
