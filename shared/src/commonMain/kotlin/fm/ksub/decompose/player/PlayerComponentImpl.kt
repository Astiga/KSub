package fm.ksub.decompose.player

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import kotlinx.coroutines.flow.SharedFlow
import fm.ksub.domain.models.TrackItem
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.logging.AppLogger
import fm.ksub.player.MediaPlayerController
import fm.ksub.playerview.PlayerViewModel

class PlayerComponentImpl(
    componentContext: ComponentContext,
    private val mediaPlayerController: MediaPlayerController,
    private val playQueueManager: PlayQueueManager,
    private val trackList: List<TrackItem>,
    private val selectedTrack: String,
    private val playerInputs: SharedFlow<PlayerComponent.Input>,
    private val logger: AppLogger,
    val output: (PlayerComponent.Output) -> Unit
) : PlayerComponent, ComponentContext by componentContext {

    override val viewModel: PlayerViewModel
        get() = instanceKeeper.getOrCreate {
            PlayerViewModel(
                mediaPlayerController = mediaPlayerController,
                playQueueManager = playQueueManager,
                trackList = trackList,
                playerInputs = playerInputs,
                selectedTrack = selectedTrack,
                logger = logger
            )
        }

    override fun onOutPut(output: PlayerComponent.Output) {
        output(output)
    }
}
