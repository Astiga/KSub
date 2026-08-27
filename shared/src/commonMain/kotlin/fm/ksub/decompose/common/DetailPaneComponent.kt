package fm.ksub.decompose.common

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import fm.ksub.decompose.albums.detail.AlbumDetailComponent
import fm.ksub.decompose.artists.detail.ArtistDetailComponent
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.domain.models.TrackItem
import kotlinx.serialization.Serializable

/**
 * A reusable host for a live detail component (album / artist / playlist) shown in the
 * wide-screen master/detail pane. A single instance is owned by each list component so the three
 * lists share all hosting and rendering logic.
 *
 * The pane holds at most one active detail at a time. Nested navigation (artist -> album,
 * playlist -> artist) replaces the pane content while keeping an in-pane back affordance.
 */
interface DetailPaneComponent {
    /**
     * The pane's navigation stack. The active child is [Child.Empty] when nothing is selected; the
     * back stack retains parent details (e.g. an artist while drilled into one of its albums) so
     * popping back is instant and does not re-fetch.
     */
    val childStack: Value<ChildStack<*, Child>>

    /** True while a detail is shown (pane visible). */
    val isActive: Value<Boolean>

    /** True while the pane has been drilled into (a nested detail can be popped). */
    val canGoBack: Value<Boolean>

    /** Start a fresh selection, replacing any current pane content. */
    fun show(config: DetailPaneConfig)

    /** Pop one nested level (artist <- album). No-op at the top level. */
    fun back()

    /** Clear the selection and hide the pane. */
    fun collapse()

    sealed class Child {
        data object Empty : Child()
        data class Album(val component: AlbumDetailComponent) : Child()
        data class Artist(val component: ArtistDetailComponent) : Child()
        data class Playlist(val component: PlaylistDetailComponent) : Child()
    }

    /** Bubbled to the host list component, then to root for shared handling. */
    sealed class Output {
        data class PlayAll(val tracks: List<TrackItem>) : Output()
        data class PlayTrack(val track: TrackItem, val allTracks: List<TrackItem>) : Output()
        data class AddToQueue(val tracks: List<TrackItem>) : Output()
        /** O1: "See all albums" produces a grid, not a detail; escape the pane to full screen. */
        data class OpenAlbumListFullScreen(val artistId: String) : Output()
    }
}

@Serializable
sealed class DetailPaneConfig {
    /** Sentinel for "nothing selected"; the stack always has a configuration. */
    @Serializable
    data object None : DetailPaneConfig()
    @Serializable
    data class Album(val id: String) : DetailPaneConfig()
    @Serializable
    data class Artist(val id: String) : DetailPaneConfig()
    @Serializable
    data class Playlist(val id: String) : DetailPaneConfig()
}

/**
 * Per-child output handlers supplied to the child factory. Keeping these as a bundle lets tests
 * inject a fake factory (avoiding Koin) while still exercising the real in-pane routing logic.
 */
class DetailPaneCallbacks(
    val onAlbumOutput: (AlbumDetailComponent.Output) -> Unit,
    val onArtistOutput: (ArtistDetailComponent.Output) -> Unit,
    val onPlaylistOutput: (PlaylistDetailComponent.Output) -> Unit,
)

fun interface DetailPaneChildFactory {
    fun create(
        config: DetailPaneConfig,
        componentContext: ComponentContext,
        callbacks: DetailPaneCallbacks,
    ): DetailPaneComponent.Child
}
