package fm.ksub.decompose.artists.detail

import fm.ksub.ui.artists.detail.ArtistDetailViewModel
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.TrackItem

interface ArtistDetailComponent {
    val viewModel: ArtistDetailViewModel
    fun onOutput(output: Output)

    sealed class Output {
        data object NavigateBack : Output()
        data class NavigateToAlbumDetail(val album: Album) : Output()
        data class NavigateToArtistAlbumList(val artistId: String) : Output()
        data class OnPlayAllSelected(val tracks: List<TrackItem>) : Output()
        data class OnTrackSelected(val track: TrackItem, val allTracks: List<TrackItem>) : Output()
        data class OnAddToQueue(val tracks: List<TrackItem>) : Output()
    }
}
