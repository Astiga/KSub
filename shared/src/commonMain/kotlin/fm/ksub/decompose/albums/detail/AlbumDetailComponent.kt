package fm.ksub.decompose.albums.detail

import fm.ksub.ui.albums.detail.AlbumDetailViewModel
import fm.ksub.domain.models.TrackItem

interface AlbumDetailComponent {
    val viewModel: AlbumDetailViewModel
    fun onOutput(output: Output)

    sealed class Output {
        data object NavigateBack : Output()
        data class OnPlayAllSelected(val tracks: List<TrackItem>) : Output()
        data class OnTrackSelected(val track: TrackItem, val allTracks: List<TrackItem>) : Output()
        data class OnAddToQueue(val tracks: List<TrackItem>) : Output()
    }
}
