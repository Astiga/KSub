package fm.ksub.domain.usecases

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import fm.ksub.ui.dashboard.BrowserState
import fm.ksub.ui.dashboard.NavigationItem
import fm.ksub.network.browser.BrowserApi
import fm.ksub.network.models.subsonic.MusicDirectoryChild
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_connection_failed
import fm.ksub.shared.generated.resources.error_loading_directory
import fm.ksub.shared.generated.resources.error_unexpected
import fm.ksub.logging.AppLogger
import fm.ksub.network.redactCredentials
import fm.ksub.network.safeMessage
import fm.ksub.ui.common.UiText

interface BrowserNavigationUseCase {
    val browserState: StateFlow<BrowserState>

    suspend fun loadRootDirectory()
    suspend fun navigateToDirectory(directory: MusicDirectoryChild)
    suspend fun navigateBack()
    suspend fun updatePlayingTrackId(trackId: String)
    suspend fun setSelectedMusicFolder(musicFolderId: Int?)
    suspend fun getTracksInDirectory(directoryId: String): List<MusicDirectoryChild>
}

class BrowserNavigationUseCaseImpl(
    private val browserRepository: BrowserApi,
    private val directoryCacheUseCase: DirectoryCacheUseCase,
    private val logger: AppLogger
) : BrowserNavigationUseCase {

    private val _browserState = MutableStateFlow<BrowserState>(BrowserState.Idle)
    override val browserState: StateFlow<BrowserState> = _browserState

    override suspend fun loadRootDirectory() {
        try {
            // Capture current state BEFORE setting to Loading
            val currentState = _browserState.value
            val selectedMusicFolderId = (currentState as? BrowserState.Success)?.selectedMusicFolderId
            val playingTrackId = (currentState as? BrowserState.Success)?.playingTrackId ?: "-1"

            _browserState.value = BrowserState.Loading

            browserRepository.getMusicFolders().onSuccess { folders ->
                coroutineScope {
                    val musicFolders = folders.filterNotNull()

                    val allChildren: List<MusicDirectoryChild?> = if (selectedMusicFolderId != null) {
                        // Filter mode: fetch only the selected music folder
                        val result = browserRepository.getMusicDirectory(selectedMusicFolderId.toString())
                        result.getOrNull()?.child ?: emptyList()
                    } else {
                        // "All music folders" mode: fetch all and flatten (current behavior)
                        val deferredDirectories = musicFolders.mapNotNull { it.id }.map { id ->
                            async {
                                browserRepository.getMusicDirectory(id.toString())
                            }
                        }

                        val directoryResults = deferredDirectories.awaitAll()
                        directoryResults.mapNotNull { result -> result.getOrNull() }
                            .flatMap { directory -> directory.child ?: emptyList() }
                    }

                    directoryCacheUseCase.storeDirectoryContents("root", allChildren)

                    _browserState.value = BrowserState.Success(
                        data = allChildren,
                        playingTrackId = playingTrackId,
                        navigationStack = emptyList(),
                        availableMusicFolders = musicFolders,
                        selectedMusicFolderId = selectedMusicFolderId
                    )
                }
            }.onFailure { error ->
                logger.error("BrowserNavigationUseCase", "Failed to load music folders: ${error.message.orEmpty().redactCredentials()}")
                _browserState.value = BrowserState.Error(UiText.Resource(Res.string.error_connection_failed, listOf(error.safeMessage())))
            }
        } catch (e: Exception) {
            logger.error("BrowserNavigationUseCase", "Unexpected error loading root directory: ${e.message.orEmpty().redactCredentials()}")
            _browserState.value = BrowserState.Error(UiText.Resource(Res.string.error_unexpected, listOf(e.safeMessage())))
        }
    }

    override suspend fun navigateToDirectory(directory: MusicDirectoryChild) {
        if (directory.isDir != true || directory.id == null) return

        val currentState = _browserState.value
        if (currentState !is BrowserState.Success) return

        _browserState.value = BrowserState.Loading

        val cachedChildren = directoryCacheUseCase.getDirectoryContents(directory.id)
        if (cachedChildren != null) {
            val newNavigationItem = NavigationItem(directory.id, directory.title ?: "", directory.coverArt)
            val updatedStack = currentState.navigationStack + newNavigationItem

            _browserState.value = BrowserState.Success(
                data = cachedChildren,
                playingTrackId = currentState.playingTrackId,
                navigationStack = updatedStack,
                availableMusicFolders = currentState.availableMusicFolders,
                selectedMusicFolderId = currentState.selectedMusicFolderId
            )
        } else {
            browserRepository.getMusicDirectory(directory.id).onSuccess { fetchedDirectory ->
                val children = fetchedDirectory.child ?: emptyList()
                directoryCacheUseCase.storeDirectoryContents(fetchedDirectory.id ?: "", children)

                val newNavigationItem = NavigationItem(fetchedDirectory.id ?: "", fetchedDirectory.name ?: "", directory.coverArt)
                val updatedStack = currentState.navigationStack + newNavigationItem

                _browserState.value = BrowserState.Success(
                    data = children,
                    playingTrackId = currentState.playingTrackId,
                    navigationStack = updatedStack,
                    availableMusicFolders = currentState.availableMusicFolders,
                    selectedMusicFolderId = currentState.selectedMusicFolderId
                )
            }.onFailure { error ->
                _browserState.value = BrowserState.Error(UiText.Resource(Res.string.error_loading_directory, listOf(error.safeMessage())))
            }
        }
    }

    override suspend fun navigateBack() {
        val currentState = _browserState.value
        if (currentState !is BrowserState.Success || currentState.navigationStack.isEmpty()) {
            loadRootDirectory()
            return
        }

        _browserState.value = BrowserState.Loading

        val updatedStack = currentState.navigationStack.dropLast(1)

        if (updatedStack.isEmpty()) {
            val cachedRootData = directoryCacheUseCase.getDirectoryContents("root")
            if (cachedRootData != null) {
                _browserState.value = BrowserState.Success(
                    data = cachedRootData,
                    playingTrackId = currentState.playingTrackId,
                    navigationStack = emptyList(),
                    availableMusicFolders = currentState.availableMusicFolders,
                    selectedMusicFolderId = currentState.selectedMusicFolderId
                )
            } else {
                loadRootDirectory()
            }
        } else {
            val lastDirectory = updatedStack.last()
            val cachedChildren = directoryCacheUseCase.getDirectoryContents(lastDirectory.id)
            if (cachedChildren != null) {
                _browserState.value = BrowserState.Success(
                    data = cachedChildren,
                    playingTrackId = currentState.playingTrackId,
                    navigationStack = updatedStack,
                    availableMusicFolders = currentState.availableMusicFolders,
                    selectedMusicFolderId = currentState.selectedMusicFolderId
                )
            } else {
                browserRepository.getMusicDirectory(lastDirectory.id).onSuccess { directory ->
                    val children = directory.child ?: emptyList()
                    directoryCacheUseCase.storeDirectoryContents(lastDirectory.id, children)
                    _browserState.value = BrowserState.Success(
                        data = children,
                        playingTrackId = currentState.playingTrackId,
                        navigationStack = updatedStack,
                        availableMusicFolders = currentState.availableMusicFolders,
                        selectedMusicFolderId = currentState.selectedMusicFolderId
                    )
                }.onFailure { error ->
                    _browserState.value = BrowserState.Error(UiText.Resource(Res.string.error_loading_directory, listOf(error.safeMessage())))
                }
            }
        }
    }

    override suspend fun updatePlayingTrackId(trackId: String) {
        val currentState = _browserState.value
        if (currentState is BrowserState.Success) {
            _browserState.value = currentState.copy(
                playingTrackId = trackId
            )
        }
    }

    override suspend fun setSelectedMusicFolder(musicFolderId: Int?) {
        val currentState = _browserState.value
        if (currentState is BrowserState.Success) {
            // Update state with new selection
            _browserState.value = currentState.copy(
                selectedMusicFolderId = musicFolderId
            )
            // Reload root folder with new filter
            loadRootDirectory()
        }
    }

    /**
     * Fetches tracks from a directory without navigating into it.
     * Returns only track items (not subdirectories).
     * Uses cache-first approach for performance.
     */
    override suspend fun getTracksInDirectory(directoryId: String): List<MusicDirectoryChild> {
        // Check cache first
        val cachedChildren = directoryCacheUseCase.getDirectoryContents(directoryId)
        if (cachedChildren != null) {
            val tracks = cachedChildren.filterNotNull().filter { it.isDir != true }
            return tracks
        }

        // Fetch from API if not cached
        val result = browserRepository.getMusicDirectory(directoryId)

        return result.fold(
            onSuccess = { directory ->
                val children = directory.child ?: emptyList()

                // Store in cache for future use
                directoryCacheUseCase.storeDirectoryContents(directoryId, children)

                // Filter to only tracks (not subdirectories)
                val tracks = children.filterNotNull().filter { it.isDir != true }
                tracks
            },
            onFailure = { error ->
                logger.error("BrowserNavigationUseCase", "Failed to fetch directory $directoryId: ${error.message.orEmpty().redactCredentials()}")
                emptyList()
            }
        )
    }
}
