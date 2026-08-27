package fm.ksub.decompose.albums.detail

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import fm.ksub.ui.albums.detail.AlbumDetailViewModel
import fm.ksub.ui.albums.detail.AlbumDetailViewModelImpl
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.AlbumDetailUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class AlbumDetailComponentImpl(
    componentContext: ComponentContext,
    private val albumId: String,
    private val output: (AlbumDetailComponent.Output) -> Unit
) : AlbumDetailComponent, ComponentContext by componentContext, KoinComponent {

    private val albumDetailUseCase: AlbumDetailUseCase by inject()
    private val playQueueManager: PlayQueueManager by inject()

    override val viewModel: AlbumDetailViewModel
        get() = instanceKeeper.getOrCreate {
            AlbumDetailViewModelImpl(
                albumId = albumId,
                albumDetailUseCase = albumDetailUseCase,
                playQueueManager = playQueueManager,
                onOutput = output
            )
        }

    override fun onOutput(output: AlbumDetailComponent.Output) {
        output(output)
    }
}
