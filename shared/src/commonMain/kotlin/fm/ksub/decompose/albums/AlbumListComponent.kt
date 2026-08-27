package fm.ksub.decompose.albums

import fm.ksub.ui.albums.AlbumListViewModel
import fm.ksub.decompose.common.DetailPaneComponent
import fm.ksub.domain.models.Album

/**
 * Component for the Album List screen
 */
interface AlbumListComponent {
    val viewModel: AlbumListViewModel

    /** Live detail pane for wide-screen master/detail. */
    val detailPane: DetailPaneComponent

    /**
     * Handle album selection
     */
    fun onAlbumClick(album: Album)

    /**
     * Handle back button click
     */
    fun onBackClick()

    /**
     * Output events from the AlbumList component
     */
    sealed class Output {
        /** Navigate to Album Detail screen */
        data class NavigateToAlbumDetail(val album: Album) : Output()

        /** Navigate back to previous screen */
        data object NavigateBack : Output()

        /** An output bubbled up from the detail pane (playback / queue / escape-to-full-screen). */
        data class PaneOutput(val output: DetailPaneComponent.Output) : Output()
    }
}
