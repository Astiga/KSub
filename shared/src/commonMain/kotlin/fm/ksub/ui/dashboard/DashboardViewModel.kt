package fm.ksub.ui.dashboard

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import fm.ksub.decompose.dashboard.DashboardComponent
import fm.ksub.domain.usecases.AuthenticationUseCase
import fm.ksub.domain.usecases.BrowserNavigationUseCase
import fm.ksub.localpersistence.LocalPersistenceComponents
import fm.ksub.network.models.subsonic.MusicDirectoryChild


class DashboardViewModel(
    private val chatDetailsInput: SharedFlow<DashboardComponent.Input>,
    private val browserNavigationUseCase: BrowserNavigationUseCase,
    private val localPersistenceComponents: LocalPersistenceComponents,
    private val authenticationUseCase: AuthenticationUseCase
) : InstanceKeeper.Instance {

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, exception ->
        exception.printStackTrace()
    }

    private val job = SupervisorJob()

    private val viewModelScope = CoroutineScope(Dispatchers.IO + coroutineExceptionHandler + job)

    val browserState: StateFlow<BrowserState> = browserNavigationUseCase.browserState

    private val _userName = MutableStateFlow("")
    val userName: StateFlow<String> = _userName

    init {
        fetchBrowseDataAndListenToTheTrackEvents()
        getUserName()
    }

    private fun fetchBrowseDataAndListenToTheTrackEvents() {
        viewModelScope.launch {
            loadRootDirectory()
        }
        viewModelScope.launch {
            listenToTrackUpdates()
        }
    }

    private fun getUserName() {
        viewModelScope.launch {
            _userName.value = localPersistenceComponents.readUserName()
        }
    }

    private suspend fun listenToTrackUpdates() {
        chatDetailsInput.collectLatest {
            when (val action = it) {
                is DashboardComponent.Input.TrackUpdated -> {
                    browserNavigationUseCase.updatePlayingTrackId(action.trackId)
                }
            }
        }
    }

    private fun loadRootDirectory() {
        viewModelScope.launch {
            browserNavigationUseCase.loadRootDirectory()
        }
    }

    fun navigateToDirectory(directory: MusicDirectoryChild) {
        viewModelScope.launch {
            browserNavigationUseCase.navigateToDirectory(directory)
        }
    }

    fun navigateBack() {
        viewModelScope.launch {
            browserNavigationUseCase.navigateBack()
        }
    }

    fun setSelectedMusicFolder(musicFolderId: Int?) {
        viewModelScope.launch {
            browserNavigationUseCase.setSelectedMusicFolder(musicFolderId)
        }
    }

    fun logout() {
        viewModelScope.launch {
            authenticationUseCase.logout()
                .onSuccess {
                }
                .onFailure { error ->
                    error.printStackTrace()
                }
        }
    }

    /**
     * Fetches tracks from a directory without navigating into it.
     * Returns only track items (not subdirectories).
     */
    suspend fun getTracksInDirectory(directoryId: String): List<MusicDirectoryChild> {
        return browserNavigationUseCase.getTracksInDirectory(directoryId)
    }

    override fun onDestroy() {
        viewModelScope.cancel()
    }
}
