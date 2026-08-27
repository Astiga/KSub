package fm.ksub.ui.dashboard

import fm.ksub.ui.dashboard.DashboardViewModel
import fm.ksub.ui.dashboard.BrowserState
import fm.ksub.ui.dashboard.NavigationItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.*
import fm.ksub.decompose.dashboard.DashboardComponent
import fm.ksub.network.models.subsonic.*
import fm.ksub.domain.usecases.AuthenticationUseCase
import fm.ksub.domain.usecases.BrowserNavigationUseCase
import fm.ksub.localpersistence.LocalPersistenceComponents
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private class TestLocalPersistenceComponents : LocalPersistenceComponents {
        override suspend fun writeUserNameAndPassword(userName: String, password: String) {
        }

        override suspend fun readUserName(): String {
            return "testUser"
        }

        override suspend fun readPassword(): String {
            return "testPassword"
        }

        override suspend fun deleteUserNameAndPassword() {
        }

        override suspend fun writeHost(host: String) {
        }

        override suspend fun readHost(): String {
            return ""
        }
    }

    private class TestBrowserNavigationUseCase : BrowserNavigationUseCase {
        val _browserState = MutableStateFlow<BrowserState>(BrowserState.Idle)
        override val browserState: StateFlow<BrowserState> = _browserState

        var loadRootDirectoryWasCalled = false
        var navigateToDirectoryWasCalled = false
        var navigateBackWasCalled = false
        var updatePlayingTrackIdWasCalled = false
        var lastDirectoryNavigatedTo: MusicDirectoryChild? = null
        var lastPlayingTrackId: String? = null

        override suspend fun loadRootDirectory() {
            loadRootDirectoryWasCalled = true
            _browserState.value = BrowserState.Success(
                data = emptyList(),
                playingTrackId = "-1",
                navigationStack = emptyList()
            )
        }

        override suspend fun navigateToDirectory(directory: MusicDirectoryChild) {
            navigateToDirectoryWasCalled = true
            lastDirectoryNavigatedTo = directory
            _browserState.value = BrowserState.Success(
                data = emptyList(),
                playingTrackId = "-1",
                navigationStack = listOf(NavigationItem(directory.id ?: "", directory.title ?: "", directory.coverArt))
            )
        }

        override suspend fun navigateBack() {
            navigateBackWasCalled = true
            _browserState.value = BrowserState.Success(
                data = emptyList(),
                playingTrackId = "-1",
                navigationStack = emptyList()
            )
        }

        override suspend fun setSelectedMusicFolder(musicFolderId: Int?) {
        }

        override suspend fun updatePlayingTrackId(trackId: String) {
            updatePlayingTrackIdWasCalled = true
            lastPlayingTrackId = trackId
            _browserState.value = BrowserState.Success(
                data = (_browserState.value as? BrowserState.Success)?.data ?: emptyList(),
                playingTrackId = trackId,
                navigationStack = (_browserState.value as? BrowserState.Success)?.navigationStack ?: emptyList()
            )
        }

        override suspend fun getTracksInDirectory(directoryId: String): List<MusicDirectoryChild> {
            return emptyList()
        }
    }

    private class TestAuthenticationUseCase : AuthenticationUseCase {
        override suspend fun login(host: String, username: String, password: String): Result<Unit> {
            return Result.success(Unit)
        }

        override suspend fun logout(): Result<Unit> {
            return Result.success(Unit)
        }

        override suspend fun isLoggedIn(): Boolean {
            return true
        }

        override suspend fun initialHost(): String = ""

        override val isHostFieldVisible: Boolean = false
    }

    @Test
    fun testInitialState() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val chatDetailsInput = MutableSharedFlow<DashboardComponent.Input>()
            val browserNavigationUseCase = TestBrowserNavigationUseCase()
            val localPersistenceComponents = TestLocalPersistenceComponents()

            val authenticationUseCase = TestAuthenticationUseCase()

            val viewModel = DashboardViewModel(
                chatDetailsInput = chatDetailsInput,
                browserNavigationUseCase = browserNavigationUseCase,
                localPersistenceComponents = localPersistenceComponents,
                authenticationUseCase = authenticationUseCase
            )

            advanceUntilIdle()

            val browserState = viewModel.browserState.value
            assertTrue(browserState is BrowserState.Idle || browserState is BrowserState.Success)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testNavigateToDirectory() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val chatDetailsInput = MutableSharedFlow<DashboardComponent.Input>()
            val browserNavigationUseCase = TestBrowserNavigationUseCase()
            val localPersistenceComponents = TestLocalPersistenceComponents()

            val authenticationUseCase = TestAuthenticationUseCase()

            val viewModel = DashboardViewModel(
                chatDetailsInput = chatDetailsInput,
                browserNavigationUseCase = browserNavigationUseCase,
                localPersistenceComponents = localPersistenceComponents,
                authenticationUseCase = authenticationUseCase
            )

            val directory = MusicDirectoryChild(
                id = "dir1",
                title = "Directory 1",
                isDir = true,
                parent = "root"
            )

            viewModel.navigateToDirectory(directory)
            advanceUntilIdle()

        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testNavigateBack() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val chatDetailsInput = MutableSharedFlow<DashboardComponent.Input>()
            val browserNavigationUseCase = TestBrowserNavigationUseCase()
            val localPersistenceComponents = TestLocalPersistenceComponents()

            val authenticationUseCase = TestAuthenticationUseCase()

            val viewModel = DashboardViewModel(
                chatDetailsInput = chatDetailsInput,
                browserNavigationUseCase = browserNavigationUseCase,
                localPersistenceComponents = localPersistenceComponents,
                authenticationUseCase = authenticationUseCase
            )

            viewModel.navigateBack()

            advanceUntilIdle()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testTrackUpdatedInput() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)

        try {
            val chatDetailsInput = MutableSharedFlow<DashboardComponent.Input>()
            val browserNavigationUseCase = TestBrowserNavigationUseCase()
            val localPersistenceComponents = TestLocalPersistenceComponents()

            val authenticationUseCase = TestAuthenticationUseCase()

            val viewModel = DashboardViewModel(
                chatDetailsInput = chatDetailsInput,
                browserNavigationUseCase = browserNavigationUseCase,
                localPersistenceComponents = localPersistenceComponents,
                authenticationUseCase = authenticationUseCase
            )

            chatDetailsInput.emit(DashboardComponent.Input.TrackUpdated("track123"))
            advanceUntilIdle()
        } finally {
            Dispatchers.resetMain()
        }
    }
}
