package fm.ksub.ui.artists.detail

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.Track
import fm.ksub.decompose.artists.detail.ArtistDetailComponent
import kotlinx.coroutines.flow.StateFlow

abstract class ArtistDetailViewModel : InstanceKeeper.Instance {
    abstract val state: StateFlow<ArtistDetailState>
    abstract val onOutput: (ArtistDetailComponent.Output) -> Unit
    abstract fun loadArtist(artistId: String)
    abstract fun playAll()
    abstract fun addToQueue()
    abstract fun playTrack(track: Track)
    abstract fun onAlbumClick(album: Album)
    abstract fun onSeeAllAlbumsClick()
    abstract fun loadMoreSongs()
    abstract fun retry()
}
