package fm.ksub.network.browser

import fm.ksub.network.browser.BrowserApi
import fm.ksub.network.models.subsonic.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserApiTest {

    private class TestBrowserApi : BrowserApi {
        var getMusicFoldersResult: Result<List<MusicFolder?>> = Result.success(emptyList())
        var getIndexesResult: Result<SubsonicResponse<GetIndexes?>> = Result.success(
            SubsonicResponse(
                SubsonicResponseData(status = "ok", version = "1.0.0", data = null)
            )
        )
        var getMusicDirectoryResult: Result<Directory> = Result.success(Directory(id = "", name = "", child = emptyList()))
        var lastDirectoryId: String? = null
        var lastStreamLinkId: String? = null
        var lastStreamLinkMaxBitRate: String? = null
        var lastStreamLinkEndpoint: String? = null
        var lastArtUrlId: String? = null

        override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
            return getMusicFoldersResult
        }

        override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
            return getIndexesResult
        }

        override suspend fun getMusicDirectory(id: String): Result<Directory> {
            lastDirectoryId = id
            return getMusicDirectoryResult
        }

        override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
            lastStreamLinkId = id
            lastStreamLinkMaxBitRate = maxBitRate
            lastStreamLinkEndpoint = endpoint
            return "http://example.com/$endpoint/$id?maxBitRate=$maxBitRate"
        }

        override suspend fun createArtUrl(id: String): String {
            lastArtUrlId = id
            return "http://example.com/art/$id"
        }
    }

    @Test
    fun testGetMusicFoldersSuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val api = TestBrowserApi()
            val musicFolder1 = MusicFolder(id = 1, name = "Folder 1")
            val musicFolder2 = MusicFolder(id = 2, name = "Folder 2")
            api.getMusicFoldersResult = Result.success(listOf(musicFolder1, musicFolder2))

            val result = api.getMusicFolders()

            assertTrue(result.isSuccess)
            val folders = result.getOrNull()
            assertEquals(2, folders?.size)
            assertEquals(1, folders?.get(0)?.id)
            assertEquals("Folder 1", folders?.get(0)?.name)
            assertEquals(2, folders?.get(1)?.id)
            assertEquals("Folder 2", folders?.get(1)?.name)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testGetMusicFoldersFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val api = TestBrowserApi()
            api.getMusicFoldersResult = Result.failure(Exception("Failed to get music folders"))

            val result = api.getMusicFolders()

            assertTrue(result.isFailure)
            assertEquals("Failed to get music folders", result.exceptionOrNull()?.message)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testGetIndexesSuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val api = TestBrowserApi()
            val getIndexes = GetIndexes(
                ignoredArticles = "The, A, An",
                index = emptyList(),
                lastModified = "123456789",
                shortcut = emptyList(),
                child = emptyList()
            )
            val subsonicResponseData = SubsonicResponseData<GetIndexes?>(
                status = "ok",
                version = "1.0.0",
                data = getIndexes
            )
            val subsonicResponse = SubsonicResponse(subsonicResponse = subsonicResponseData)
            api.getIndexesResult = Result.success(subsonicResponse)

            val result = api.getIndexes()

            assertTrue(result.isSuccess)
            val response = result.getOrNull()
            assertEquals("ok", response?.subsonicResponse?.status)
            assertEquals("1.0.0", response?.subsonicResponse?.version)
            assertEquals("The, A, An", response?.subsonicResponse?.data?.ignoredArticles)
            assertEquals("123456789", response?.subsonicResponse?.data?.lastModified)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testGetIndexesFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val api = TestBrowserApi()
            api.getIndexesResult = Result.failure(Exception("Failed to get indexes"))

            val result = api.getIndexes()

            assertTrue(result.isFailure)
            assertEquals("Failed to get indexes", result.exceptionOrNull()?.message)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testGetMusicDirectorySuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val api = TestBrowserApi()
            val directoryId = "dir1"
            val child1 = MusicDirectoryChild(
                id = "child1",
                title = "Child 1",
                isDir = true,
                parent = directoryId,
                artist = null,
                coverArt = null,
                streamingLink = null
            )
            val child2 = MusicDirectoryChild(
                id = "child2",
                title = "Child 2",
                isDir = false,
                parent = directoryId,
                artist = "Artist 2",
                coverArt = "coverArt2",
                streamingLink = "streamingLink2"
            )
            val directory = Directory(
                id = directoryId,
                name = "Directory 1",
                child = listOf(child1, child2)
            )
            api.getMusicDirectoryResult = Result.success(directory)

            val result = api.getMusicDirectory(directoryId)

            assertTrue(result.isSuccess)
            val dir = result.getOrNull()
            assertEquals(directoryId, api.lastDirectoryId)
            assertEquals(directoryId, dir?.id)
            assertEquals("Directory 1", dir?.name)
            assertEquals(2, dir?.child?.size)
            assertEquals("child1", dir?.child?.get(0)?.id)
            assertEquals("Child 1", dir?.child?.get(0)?.title)
            assertTrue(dir?.child?.get(0)?.isDir == true)
            assertEquals("child2", dir?.child?.get(1)?.id)
            assertEquals("Child 2", dir?.child?.get(1)?.title)
            assertEquals(false, dir?.child?.get(1)?.isDir)
            assertEquals("Artist 2", dir?.child?.get(1)?.artist)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testGetMusicDirectoryFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val api = TestBrowserApi()
            val directoryId = "dir1"
            api.getMusicDirectoryResult = Result.failure(Exception("Failed to get music directory"))

            val result = api.getMusicDirectory(directoryId)

            assertTrue(result.isFailure)
            assertEquals(directoryId, api.lastDirectoryId)
            assertEquals("Failed to get music directory", result.exceptionOrNull()?.message)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testCreateStreamLink() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val api = TestBrowserApi()
            val id = "track1"
            val maxBitRate = "320"
            val endpoint = "stream"

            val result = api.createStreamLink(id, maxBitRate, endpoint)

            assertEquals(id, api.lastStreamLinkId)
            assertEquals(maxBitRate, api.lastStreamLinkMaxBitRate)
            assertEquals(endpoint, api.lastStreamLinkEndpoint)
            assertEquals("http://example.com/$endpoint/$id?maxBitRate=$maxBitRate", result)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testCreateArtUrl() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val api = TestBrowserApi()
            val id = "art1"

            val result = api.createArtUrl(id)

            assertEquals(id, api.lastArtUrlId)
            assertEquals("http://example.com/art/$id", result)
        } finally {
            Dispatchers.resetMain()
        }
    }
}