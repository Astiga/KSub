package fm.ksub.ui.playlists.detail

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.domain.models.Track
import kotlinx.coroutines.flow.StateFlow

abstract class PlaylistDetailViewModel : InstanceKeeper.Instance {
    abstract val state: StateFlow<PlaylistDetailState>
    abstract val onOutput: (PlaylistDetailComponent.Output) -> Unit
    abstract fun loadPlaylist(playlistId: String)
    abstract fun playAll()
    abstract fun addToQueue()
    abstract fun playTrack(track: Track)
    abstract fun retry()
}
