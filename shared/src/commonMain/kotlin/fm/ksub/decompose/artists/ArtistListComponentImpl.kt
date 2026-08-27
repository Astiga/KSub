package fm.ksub.decompose.artists

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import fm.ksub.ui.artists.ArtistListViewModel
import fm.ksub.decompose.common.DetailPaneComponent
import fm.ksub.decompose.common.DetailPaneComponentImpl
import fm.ksub.domain.models.Artist
import fm.ksub.domain.usecases.ArtistListUseCase

/**
 * Implementation of ArtistListComponent
 */
class ArtistListComponentImpl(
    componentContext: ComponentContext,
    artistListUseCase: ArtistListUseCase,
    private val output: (ArtistListComponent.Output) -> Unit
) : ArtistListComponent, ComponentContext by componentContext {

    override val viewModel: ArtistListViewModel = instanceKeeper.getOrCreate {
        ArtistListViewModel(artistListUseCase)
    }

    override val detailPane: DetailPaneComponent = DetailPaneComponentImpl(
        componentContext = childContext(key = "detailPane"),
        output = { output(ArtistListComponent.Output.PaneOutput(it)) },
    )

    /**
     * Handle artist selection
     */
    override fun onArtistClick(artist: Artist) {
        output(ArtistListComponent.Output.NavigateToArtistDetail(artist))
    }

    /**
     * Handle back button click
     */
    override fun onBackClick() {
        output(ArtistListComponent.Output.NavigateBack)
    }
}
