package fm.ksub.decompose.playlists

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import fm.ksub.ui.playlists.PlaylistListViewModel
import fm.ksub.decompose.common.DetailPaneComponent
import fm.ksub.decompose.common.DetailPaneComponentImpl
import fm.ksub.domain.models.Playlist
import fm.ksub.domain.usecases.PlaylistListUseCase

/**
 * Implementation of PlaylistListComponent
 */
class PlaylistListComponentImpl(
    componentContext: ComponentContext,
    playlistListUseCase: PlaylistListUseCase,
    private val output: (PlaylistListComponent.Output) -> Unit
) : PlaylistListComponent, ComponentContext by componentContext {

    override val viewModel: PlaylistListViewModel = instanceKeeper.getOrCreate {
        PlaylistListViewModel(playlistListUseCase)
    }

    override val detailPane: DetailPaneComponent = DetailPaneComponentImpl(
        componentContext = childContext(key = "detailPane"),
        output = { output(PlaylistListComponent.Output.PaneOutput(it)) },
    )

    /**
     * Handle playlist selection
     */
    override fun onPlaylistClick(playlist: Playlist) {
        output(PlaylistListComponent.Output.NavigateToPlaylistDetail(playlist))
    }

    /**
     * Handle back button click
     */
    override fun onBackClick() {
        output(PlaylistListComponent.Output.NavigateBack)
    }
}
