package fm.ksub.ui.common

import androidx.compose.runtime.Composable
import com.arkivanov.decompose.router.stack.ChildStack
import fm.ksub.ui.albums.detail.AlbumDetailScreen
import fm.ksub.ui.artists.detail.ArtistDetailScreen
import fm.ksub.ui.playlists.detail.PlaylistDetailScreen
import fm.ksub.decompose.common.DetailPaneComponent

/**
 * Renders the active detail-pane child as an embedded (app-bar-less) detail screen. Shared across
 * the album / artist / playlist list screens so embedded rendering is not copy-pasted per list.
 */
@Composable
fun DetailPaneHost(stack: ChildStack<*, DetailPaneComponent.Child>) {
    when (val child = stack.active.instance) {
        is DetailPaneComponent.Child.Album -> AlbumDetailScreen(child.component, embedded = true)
        is DetailPaneComponent.Child.Artist -> ArtistDetailScreen(child.component, embedded = true)
        is DetailPaneComponent.Child.Playlist -> PlaylistDetailScreen(child.component, embedded = true)
        DetailPaneComponent.Child.Empty -> Unit
    }
}
