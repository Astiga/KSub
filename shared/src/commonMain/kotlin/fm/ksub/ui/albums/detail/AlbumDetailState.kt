package fm.ksub.ui.albums.detail

import fm.ksub.ui.common.UiText
import fm.ksub.domain.models.AlbumDetail

/**
 * State for the Album Detail screen.
 */
sealed class AlbumDetailState {
    data object Initial : AlbumDetailState()
    data object Loading : AlbumDetailState()
    data class Success(
        val album: AlbumDetail,
        val currentlyPlayingTrackId: String? = null
    ) : AlbumDetailState()
    data class Error(val message: UiText?) : AlbumDetailState()
}
