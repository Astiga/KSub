package fm.ksub.domain.usecases

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_connection_failed
import fm.ksub.shared.generated.resources.error_loading_directory
import fm.ksub.logging.AppLogger
import fm.ksub.logging.LogLevel
import fm.ksub.logging.RecordingAppLogger
import fm.ksub.ui.common.UiText
import fm.ksub.ui.dashboard.BrowserState
import fm.ksub.domain.usecases.BrowserNavigationUseCaseImpl
import fm.ksub.domain.usecases.DirectoryCacheUseCase
import fm.ksub.network.browser.BrowserApi
import fm.ksub.network.models.subsonic.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserNavigationUseCaseTest {

    private fun createMusicFoldersSuccess(): Result<List<MusicFolder?>> {
        val musicFolder1 = MusicFolder(id = 1, name = "Folder 1")
        val musicFolder2 = MusicFolder(id = 2, name = "Folder 2")
        return Result.success(listOf(musicFolder1, musicFolder2))
    }

    private fun createMusicFoldersEmpty(): Result<List<MusicFolder?>> {
        return Result.success(emptyList())
    }

    private fun createMusicFoldersFailure(): Result<List<MusicFolder?>> {
        return Result.failure(Exception("Failed to get music folders"))
    }

    private fun createMusicFoldersFailureWithCredentialUrl(): Result<List<MusicFolder?>> =
        Result.failure(
            Exception(
                "Client request(GET http://host/rest/getMusicFolders.view" +
                    "?u=dan&p=enc:6d79736563726574&v=1.16.1&c=KSub&f=json) invalid: 401 Unauthorized"
            )
        )

    private fun createMusicDirectorySuccess(id: String): Result<Directory> {
        val child1 = MusicDirectoryChild(
            id = "child1",
            title = "Child 1",
            isDir = true,
            parent = id
        )
        val child2 = MusicDirectoryChild(
            id = "child2",
            title = "Child 2",
            isDir = false,
            artist = "Artist 2",
            coverArt = "coverArt2",
            parent = id
        )
        return Result.success(
            Directory(
                id = id,
                name = "Directory $id",
                child = listOf(child1, child2)
            )
        )
    }

    private fun createMusicDirectoryEmpty(id: String): Result<Directory> {
        return Result.success(
            Directory(
                id = id,
                name = "Directory $id",
                child = emptyList()
            )
        )
    }

    private fun createMusicDirectoryFailure(): Result<Directory> {
        return Result.failure(Exception("Failed to get music directory"))
    }

    private fun makeUseCase(
        browserApi: BrowserApi,
        cache: DirectoryCacheUseCase,
        logger: AppLogger = RecordingAppLogger()
    ) = BrowserNavigationUseCaseImpl(browserApi, cache, logger)

    @Test
    fun testBrowseSuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            // Initial state should be Idle
            assertTrue(useCase.browserState.value is BrowserState.Idle)

            useCase.loadRootDirectory()

            advanceUntilIdle()

            // State should change to Success
            assertTrue(useCase.browserState.value is BrowserState.Success)

            // Verify the data
            val successState = useCase.browserState.value as BrowserState.Success
            assertEquals(4, successState.data.size) // 2 children from each of the 2 folders
            assertEquals(emptyList(), successState.navigationStack)
            assertEquals("-1", successState.playingTrackId)
            assertEquals(2, successState.availableMusicFolders.size)
            assertEquals(null, successState.selectedMusicFolderId)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testBrowseEmptyFolders() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersEmpty()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            assertTrue(useCase.browserState.value is BrowserState.Idle)

            useCase.loadRootDirectory()

            advanceUntilIdle()

            assertTrue(useCase.browserState.value is BrowserState.Success)

            val successState = useCase.browserState.value as BrowserState.Success
            assertEquals(0, successState.data.size)
            assertEquals(emptyList(), successState.navigationStack)
            assertEquals("-1", successState.playingTrackId)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testBrowseFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersFailure()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            assertTrue(useCase.browserState.value is BrowserState.Idle)

            useCase.loadRootDirectory()

            advanceUntilIdle()

            assertTrue(useCase.browserState.value is BrowserState.Error)

            val errorState = useCase.browserState.value as BrowserState.Error
            assertEquals(
                UiText.Resource(Res.string.error_connection_failed, listOf("Failed to get music folders")),
                errorState.message
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testNavigateToDirectorySuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            useCase.loadRootDirectory()

            val directory = MusicDirectoryChild(
                id = "dir1",
                title = "Directory 1",
                isDir = true,
                parent = "root"
            )

            useCase.navigateToDirectory(directory)

            advanceUntilIdle()

            assertTrue(useCase.browserState.value is BrowserState.Success)

            val successState = useCase.browserState.value as BrowserState.Success
            assertEquals(2, successState.data.size)
            assertEquals(1, successState.navigationStack.size)
            assertEquals("dir1", successState.navigationStack[0].id)
            assertEquals("Directory dir1", successState.navigationStack[0].title)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testNavigateToDirectoryWithCache() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    if (directoryId == "dir1" && !cache.containsKey(directoryId)) {
                        val child1 = MusicDirectoryChild(
                            id = "cachedChild1",
                            title = "Cached Child 1",
                            isDir = true,
                            parent = directoryId
                        )
                        val child2 = MusicDirectoryChild(
                            id = "cachedChild2",
                            title = "Cached Child 2",
                            isDir = false,
                            parent = directoryId
                        )
                        cache[directoryId] = listOf(child1, child2)
                    }
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            useCase.loadRootDirectory()

            // Create a directory to navigate to
            val directory = MusicDirectoryChild(
                id = "dir1",
                title = "Directory 1",
                isDir = true,
                parent = "root"
            )


            useCase.navigateToDirectory(directory)

            advanceUntilIdle()

            assertTrue(useCase.browserState.value is BrowserState.Success)

            val successState = useCase.browserState.value as BrowserState.Success
            assertEquals(2, successState.data.size)
            assertEquals("cachedChild1", successState.data[0]?.id)
            assertEquals("cachedChild2", successState.data[1]?.id)
            assertEquals(1, successState.navigationStack.size)
            assertEquals("dir1", successState.navigationStack[0].id)
            assertEquals("Directory 1", successState.navigationStack[0].title)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testNavigateToDirectoryFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectoryFailure()
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            useCase.loadRootDirectory()

            val directory = MusicDirectoryChild(
                id = "dir1",
                title = "Directory 1",
                isDir = true,
                parent = "root"
            )

            useCase.navigateToDirectory(directory)

            advanceUntilIdle()

            assertTrue(useCase.browserState.value is BrowserState.Error)

            val errorState = useCase.browserState.value as BrowserState.Error
            assertEquals(
                UiText.Resource(Res.string.error_loading_directory, listOf("Failed to get music directory")),
                errorState.message
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testNavigateBack() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            useCase.loadRootDirectory()

            val directory = MusicDirectoryChild(
                id = "dir1",
                title = "Directory 1",
                isDir = true,
                parent = "root"
            )


            useCase.navigateToDirectory(directory)
            advanceUntilIdle()

            val directoryState = useCase.browserState.value as BrowserState.Success
            assertEquals(1, directoryState.navigationStack.size)

            useCase.navigateBack()

            advanceUntilIdle()

            assertTrue(useCase.browserState.value is BrowserState.Success)

            val rootState = useCase.browserState.value as BrowserState.Success
            assertEquals(0, rootState.navigationStack.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testUpdatePlayingTrackId() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            useCase.loadRootDirectory()

            advanceUntilIdle()

            useCase.updatePlayingTrackId("track123")

            advanceUntilIdle()

            val state = useCase.browserState.value as BrowserState.Success
            assertEquals("track123", state.playingTrackId)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testBrowseWithSelectedMusicFolderFilter() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            // First browse to set initial state
            useCase.loadRootDirectory()
            advanceUntilIdle()

            // Set selected music folder to filter by music folder 1
            useCase.setSelectedMusicFolder(1)
            advanceUntilIdle()

            // State should show only music folder 1's children
            assertTrue(useCase.browserState.value is BrowserState.Success)
            val successState = useCase.browserState.value as BrowserState.Success
            assertEquals(2, successState.data.size) // Only 2 children from music folder 1
            assertEquals(1, successState.selectedMusicFolderId)
            assertEquals(2, successState.availableMusicFolders.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testSetSelectedMusicFolderToNull() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            // First browse with filter
            useCase.loadRootDirectory()
            advanceUntilIdle()
            useCase.setSelectedMusicFolder(1)
            advanceUntilIdle()

            // Now set to null (all music folders)
            useCase.setSelectedMusicFolder(null)
            advanceUntilIdle()

            // State should show all children
            assertTrue(useCase.browserState.value is BrowserState.Success)
            val successState = useCase.browserState.value as BrowserState.Success
            assertEquals(4, successState.data.size) // All 4 children from both music folders
            assertEquals(null, successState.selectedMusicFolderId)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testNavigateToDirectoryPreservesMusicFolderFilter() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            // Browse and set filter
            useCase.loadRootDirectory()
            advanceUntilIdle()
            useCase.setSelectedMusicFolder(1)
            advanceUntilIdle()

            // Navigate to directory
            val directory = MusicDirectoryChild(
                id = "dir1",
                title = "Directory 1",
                isDir = true,
                parent = "root"
            )
            useCase.navigateToDirectory(directory)
            advanceUntilIdle()

            // Verify filter is preserved
            assertTrue(useCase.browserState.value is BrowserState.Success)
            val successState = useCase.browserState.value as BrowserState.Success
            assertEquals(1, successState.selectedMusicFolderId)
            assertEquals(2, successState.availableMusicFolders.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testNavigateBackPreservesMusicFolderFilter() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
                    return createMusicFoldersSuccess()
                }

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> {
                    return createMusicDirectorySuccess(id)
                }

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                    return "http://example.com/stream/$id"
                }

                override suspend fun createArtUrl(id: String): String {
                    return "http://example.com/art/$id"
                }
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()

                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }

                override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
                    return cache[directoryId]
                }

                override fun hasDirectoryContents(directoryId: String): Boolean {
                    return cache.containsKey(directoryId)
                }
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase)

            // Browse, set filter, and navigate
            useCase.loadRootDirectory()
            advanceUntilIdle()
            useCase.setSelectedMusicFolder(1)
            advanceUntilIdle()

            val directory = MusicDirectoryChild(
                id = "dir1",
                title = "Directory 1",
                isDir = true,
                parent = "root"
            )
            useCase.navigateToDirectory(directory)
            advanceUntilIdle()

            // Navigate back
            useCase.navigateBack()
            advanceUntilIdle()

            // Verify filter is still preserved
            assertTrue(useCase.browserState.value is BrowserState.Success)
            val successState = useCase.browserState.value as BrowserState.Success
            assertEquals(1, successState.selectedMusicFolderId)
            assertEquals(0, successState.navigationStack.size) // Back at root
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testGetTracksInDirectoryLogsErrorWhenFetchFails() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> =
                    createMusicFoldersSuccess()

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> =
                    createMusicDirectoryFailure()

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String) =
                    "http://example.com/stream/$id"

                override suspend fun createArtUrl(id: String) = "http://example.com/art/$id"
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()
                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }
                override fun getDirectoryContents(directoryId: String) = cache[directoryId]
                override fun hasDirectoryContents(directoryId: String) = cache.containsKey(directoryId)
            }

            val logger = RecordingAppLogger()
            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase, logger)

            val tracks = useCase.getTracksInDirectory("folder-42")
            advanceUntilIdle()

            assertEquals(emptyList<MusicDirectoryChild>(), tracks)

            val errors = logger.entriesAt(LogLevel.ERROR)
            assertEquals(1, errors.size, "A failed directory fetch should log exactly one error")
            assertTrue(
                errors.single().message.contains("folder-42"),
                "The logged error must name the directory that failed, or the log is not actionable"
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testLoadRootDirectoryLogsErrorWhenMusicFoldersFail() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> =
                    createMusicFoldersFailure()

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> =
                    createMusicDirectorySuccess(id)

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String) =
                    "http://example.com/stream/$id"

                override suspend fun createArtUrl(id: String) = "http://example.com/art/$id"
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()
                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }
                override fun getDirectoryContents(directoryId: String) = cache[directoryId]
                override fun hasDirectoryContents(directoryId: String) = cache.containsKey(directoryId)
            }

            val logger = RecordingAppLogger()
            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase, logger)

            useCase.loadRootDirectory()
            advanceUntilIdle()

            assertTrue(
                useCase.browserState.value is BrowserState.Error,
                "A failed getMusicFolders should still surface BrowserState.Error to the UI"
            )
            assertEquals(
                1,
                logger.entriesAt(LogLevel.ERROR).size,
                "The same failure should also reach the exported log exactly once"
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testLoadRootDirectoryDoesNotLogCredentials() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> =
                    createMusicFoldersFailureWithCredentialUrl()

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> =
                    createMusicDirectorySuccess(id)

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String) =
                    "http://example.com/stream/$id"

                override suspend fun createArtUrl(id: String) = "http://example.com/art/$id"
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()
                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }
                override fun getDirectoryContents(directoryId: String) = cache[directoryId]
                override fun hasDirectoryContents(directoryId: String) = cache.containsKey(directoryId)
            }

            val logger = RecordingAppLogger()
            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase, logger)

            useCase.loadRootDirectory()
            advanceUntilIdle()

            val logged = logger.entriesAt(LogLevel.ERROR).single().message

            assertFalse(
                logged.contains("6d79736563726574"),
                "The hex-encoded password must never reach the log file that support receives"
            )
            assertTrue(
                logged.contains("p=REDACTED"),
                "The parameter should be redacted rather than dropped, so a reader can see it was removed"
            )
            assertTrue(
                logged.contains("401"),
                "Redaction must preserve the diagnostic part of the message, or the logging is pointless"
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    /**
     * The on-screen companion to [testLoadRootDirectoryDoesNotLogCredentials]. `BrowserState.Error`
     * renders as "Connection failed: %1$s", so without redaction the password appears in an error
     * banner the user is being invited to screenshot into a bug report.
     */
    @Test
    fun testLoadRootDirectoryDoesNotRenderCredentials() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val mockBrowserApi = object : BrowserApi {
                override suspend fun getMusicFolders(): Result<List<MusicFolder?>> =
                    createMusicFoldersFailureWithCredentialUrl()

                override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
                    throw NotImplementedError("Not needed for this test")
                }

                override suspend fun getMusicDirectory(id: String): Result<Directory> =
                    createMusicDirectorySuccess(id)

                override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String) =
                    "http://example.com/stream/$id"

                override suspend fun createArtUrl(id: String) = "http://example.com/art/$id"
            }

            val mockDirectoryCacheUseCase = object : DirectoryCacheUseCase {
                private val cache = mutableMapOf<String, List<MusicDirectoryChild?>>()
                override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
                    cache[directoryId] = contents
                }
                override fun getDirectoryContents(directoryId: String) = cache[directoryId]
                override fun hasDirectoryContents(directoryId: String) = cache.containsKey(directoryId)
            }

            val useCase = makeUseCase(mockBrowserApi, mockDirectoryCacheUseCase, RecordingAppLogger())

            useCase.loadRootDirectory()
            advanceUntilIdle()

            val errorState = useCase.browserState.value as BrowserState.Error
            val arg = (errorState.message as UiText.Resource).args.single() as String

            assertFalse(
                arg.contains("6d79736563726574"),
                "The hex-encoded password must never be drawn on screen"
            )
            assertTrue(
                arg.contains("p=REDACTED"),
                "The parameter should be redacted rather than dropped, so a reader can see it was removed"
            )
            assertTrue(
                arg.contains("401"),
                "Redaction must preserve the diagnostic part of the message"
            )
        } finally {
            Dispatchers.resetMain()
        }
    }
}
