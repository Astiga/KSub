package fm.ksub.decompose.artists.detail

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import fm.ksub.ui.artists.detail.ArtistDetailViewModel
import fm.ksub.ui.artists.detail.ArtistDetailViewModelImpl
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.ArtistDetailUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class ArtistDetailComponentImpl(
    componentContext: ComponentContext,
    private val artistId: String,
    private val output: (ArtistDetailComponent.Output) -> Unit
) : ArtistDetailComponent, ComponentContext by componentContext, KoinComponent {

    private val artistDetailUseCase: ArtistDetailUseCase by inject()
    private val playQueueManager: PlayQueueManager by inject()

    override val viewModel: ArtistDetailViewModel
        get() = instanceKeeper.getOrCreate {
            ArtistDetailViewModelImpl(
                artistId = artistId,
                artistDetailUseCase = artistDetailUseCase,
                playQueueManager = playQueueManager,
                onOutput = output
            )
        }

    override fun onOutput(output: ArtistDetailComponent.Output) {
        output(output)
    }
}
