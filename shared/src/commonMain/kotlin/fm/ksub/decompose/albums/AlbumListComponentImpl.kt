package fm.ksub.decompose.albums

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import fm.ksub.ui.albums.AlbumListViewModel
import fm.ksub.decompose.common.DetailPaneComponent
import fm.ksub.decompose.common.DetailPaneComponentImpl
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.domain.usecases.AlbumListUseCase

/**
 * Implementation of AlbumListComponent
 */
class AlbumListComponentImpl(
    componentContext: ComponentContext,
    albumListUseCase: AlbumListUseCase,
    initialSortType: AlbumSortType,
    private val artistId: String? = null,
    private val output: (AlbumListComponent.Output) -> Unit
) : AlbumListComponent, ComponentContext by componentContext {

    override val viewModel: AlbumListViewModel = instanceKeeper.getOrCreate {
        AlbumListViewModel(albumListUseCase, initialSortType, artistId)
    }

    override val detailPane: DetailPaneComponent = DetailPaneComponentImpl(
        componentContext = childContext(key = "detailPane"),
        output = { output(AlbumListComponent.Output.PaneOutput(it)) },
    )

    /**
     * Handle album selection (compact / full-screen push)
     */
    override fun onAlbumClick(album: Album) {
        output(AlbumListComponent.Output.NavigateToAlbumDetail(album))
    }

    /**
     * Handle back button click
     */
    override fun onBackClick() {
        output(AlbumListComponent.Output.NavigateBack)
    }
}
