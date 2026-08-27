package fm.ksub.decompose.playlists.detail

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import fm.ksub.ui.playlists.detail.PlaylistDetailViewModel
import fm.ksub.ui.playlists.detail.PlaylistDetailViewModelImpl
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.PlaylistDetailUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class PlaylistDetailComponentImpl(
    componentContext: ComponentContext,
    private val playlistId: String,
    private val output: (PlaylistDetailComponent.Output) -> Unit
) : PlaylistDetailComponent, ComponentContext by componentContext, KoinComponent {

    private val playlistDetailUseCase: PlaylistDetailUseCase by inject()
    private val playQueueManager: PlayQueueManager by inject()

    override val viewModel: PlaylistDetailViewModel
        get() = instanceKeeper.getOrCreate {
            PlaylistDetailViewModelImpl(
                playlistId = playlistId,
                playlistDetailUseCase = playlistDetailUseCase,
                playQueueManager = playQueueManager,
                onOutput = output
            )
        }

    override fun onOutput(output: PlaylistDetailComponent.Output) {
        output(output)
    }
}
