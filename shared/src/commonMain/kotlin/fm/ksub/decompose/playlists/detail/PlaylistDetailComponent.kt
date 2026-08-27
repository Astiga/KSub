package fm.ksub.decompose.playlists.detail

import fm.ksub.ui.playlists.detail.PlaylistDetailViewModel
import fm.ksub.domain.models.TrackItem

interface PlaylistDetailComponent {
    val viewModel: PlaylistDetailViewModel
    fun onOutput(output: Output)

    sealed class Output {
        data object NavigateBack : Output()
        data class OnPlayAllSelected(val tracks: List<TrackItem>) : Output()
        data class OnTrackSelected(val track: TrackItem, val allTracks: List<TrackItem>) : Output()
        data class OnAddToQueue(val tracks: List<TrackItem>) : Output()
        data class OnArtistSelected(val artistId: String) : Output()
    }
}
