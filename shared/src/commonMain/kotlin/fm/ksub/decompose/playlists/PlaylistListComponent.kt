package fm.ksub.decompose.playlists

import fm.ksub.ui.playlists.PlaylistListViewModel
import fm.ksub.decompose.common.DetailPaneComponent
import fm.ksub.domain.models.Playlist

/**
 * Component for the Playlist List screen
 */
interface PlaylistListComponent {
    val viewModel: PlaylistListViewModel

    /** Live detail pane for wide-screen master/detail. */
    val detailPane: DetailPaneComponent

    /**
     * Handle playlist selection
     */
    fun onPlaylistClick(playlist: Playlist)

    /**
     * Handle back button click
     */
    fun onBackClick()

    /**
     * Output events from the PlaylistList component
     */
    sealed class Output {
        /** Navigate back to previous screen */
        data object NavigateBack : Output()

        /** Navigate to playlist detail */
        data class NavigateToPlaylistDetail(val playlist: Playlist) : Output()

        /** An output bubbled up from the detail pane (playback / queue / escape-to-full-screen). */
        data class PaneOutput(val output: DetailPaneComponent.Output) : Output()
    }
}
