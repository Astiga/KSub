package fm.ksub.decompose.artists

import fm.ksub.ui.artists.ArtistListViewModel
import fm.ksub.decompose.common.DetailPaneComponent
import fm.ksub.domain.models.Artist

/**
 * Component for the Artist List screen
 */
interface ArtistListComponent {
    val viewModel: ArtistListViewModel

    /** Live detail pane for wide-screen master/detail. */
    val detailPane: DetailPaneComponent

    /**
     * Handle artist selection
     */
    fun onArtistClick(artist: Artist)

    /**
     * Handle back button click
     */
    fun onBackClick()

    /**
     * Output events from the ArtistList component
     */
    sealed class Output {
        /** Navigate back to previous screen */
        data object NavigateBack : Output()

        /** Navigate to artist detail screen */
        data class NavigateToArtistDetail(val artist: Artist) : Output()

        /** An output bubbled up from the detail pane (playback / queue / escape-to-full-screen). */
        data class PaneOutput(val output: DetailPaneComponent.Output) : Output()
    }
}
