package fm.ksub.ui.dashboard

import fm.ksub.ui.common.UiText
import fm.ksub.network.models.subsonic.MusicDirectoryChild
import fm.ksub.network.models.subsonic.MusicFolder


sealed class BrowserState {
    data object Idle : BrowserState()
    data object Loading : BrowserState()
    data class Success(
        val data: List<MusicDirectoryChild?>,
        val playingTrackId: String,
        val navigationStack: List<NavigationItem> = emptyList(),
        val availableMusicFolders: List<MusicFolder> = emptyList(),
        val selectedMusicFolderId: Int? = null
    ) : BrowserState()

    data class Error(val message: UiText) : BrowserState()
}

data class NavigationItem(
    val id: String,
    val title: String,
    val coverArt: String? = null
)
