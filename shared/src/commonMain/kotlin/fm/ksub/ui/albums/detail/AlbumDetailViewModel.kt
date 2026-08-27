package fm.ksub.ui.albums.detail

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import fm.ksub.decompose.albums.detail.AlbumDetailComponent
import fm.ksub.domain.models.Track
import fm.ksub.domain.usecases.AlbumDetailUseCase
import kotlinx.coroutines.flow.StateFlow

abstract class AlbumDetailViewModel : InstanceKeeper.Instance {
    abstract val state: StateFlow<AlbumDetailState>
    abstract val onOutput: (AlbumDetailComponent.Output) -> Unit
    abstract fun loadAlbum(albumId: String)
    abstract fun playAll()
    abstract fun addToQueue()
    abstract fun playTrack(track: Track)
    abstract fun retry()
}
