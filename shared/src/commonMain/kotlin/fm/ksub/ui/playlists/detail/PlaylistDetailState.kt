package fm.ksub.ui.playlists.detail

import fm.ksub.ui.common.UiText
import fm.ksub.domain.models.PlaylistDetail

sealed class PlaylistDetailState {
    data object Initial : PlaylistDetailState()
    data object Loading : PlaylistDetailState()
    data class Success(
        val playlist: PlaylistDetail,
        val currentlyPlayingTrackId: String? = null
    ) : PlaylistDetailState()
    data class Error(val message: UiText?) : PlaylistDetailState()
}
