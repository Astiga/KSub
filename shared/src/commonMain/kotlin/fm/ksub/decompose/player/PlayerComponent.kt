package fm.ksub.decompose.player

import fm.ksub.domain.models.TrackItem
import fm.ksub.playerview.PlayerViewModel

interface PlayerComponent {
    val viewModel: PlayerViewModel

    fun onOutPut(output: Output)

    sealed class Output {
        data object OnPause : Output()
        data object OnPlay : Output()
        data class OnTrackUpdated(val trackId: String) : Output()
    }

    sealed interface Input {
        data class PlayTrack(val trackId: String, val tracksList: List<TrackItem>) : Input
        data class UpdateTracks(val tracksList: List<TrackItem>) : Input
        data class PlayNow(val track: TrackItem) : Input
        data class AddToQueue(val track: TrackItem) : Input
        data class PlayAllTracks(val tracks: List<TrackItem>) : Input
        data class AddAllTracks(val tracks: List<TrackItem>) : Input
    }

}
