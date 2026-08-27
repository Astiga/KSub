package fm.ksub.ui.artists.detail

import fm.ksub.ui.common.UiText
import fm.ksub.domain.models.ArtistDetail

sealed class ArtistDetailState {
    object Initial : ArtistDetailState()
    object Loading : ArtistDetailState()
    data class Success(
        val artist: ArtistDetail,
        val currentlyPlayingTrackId: String? = null,
        val isLoadingMoreSongs: Boolean = false
    ) : ArtistDetailState()
    data class Error(val message: UiText?) : ArtistDetailState()
}
