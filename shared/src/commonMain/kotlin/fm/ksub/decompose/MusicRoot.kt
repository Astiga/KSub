package fm.ksub.decompose

import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import fm.ksub.decompose.dashboard.DashboardComponent
import fm.ksub.decompose.albums.AlbumListComponent
import fm.ksub.decompose.artists.ArtistListComponent
import fm.ksub.decompose.albums.detail.AlbumDetailComponent
import fm.ksub.decompose.artists.detail.ArtistDetailComponent
import fm.ksub.decompose.library.LibraryComponent
import fm.ksub.decompose.login.LoginComponent
import fm.ksub.decompose.player.PlayerComponent
import fm.ksub.decompose.playlists.PlaylistListComponent
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.decompose.splash.SplashComponent

interface MusicRoot {

    val childStack: Value<ChildStack<*, Child>>
    val dialogOverlay: Value<ChildSlot<*, PlayerComponent>>

    /**
     * Navigate back in the navigation stack
     */
    fun navigateBack()

    sealed class Child {
        data class Splash(val splashComponent: SplashComponent) : Child()
        data class Login(val loginComponent: LoginComponent) : Child()
        data class Dashboard(val detailsComponent: DashboardComponent) : Child()

        // Library screen
        data class Library(val libraryComponent: LibraryComponent) : Child()

        // Album list screen
        data class AlbumList(val component: AlbumListComponent) : Child()

        // Artist list screen
        data class ArtistList(val component: ArtistListComponent) : Child()

        // Playlist list screen
        data class PlaylistList(val component: PlaylistListComponent) : Child()

        // Album detail screen
        data class AlbumDetail(val component: AlbumDetailComponent) : Child()
        // Artist detail screen
        data class ArtistDetail(val component: ArtistDetailComponent) : Child()
        // Playlist detail screen
        data class PlaylistDetail(val component: PlaylistDetailComponent) : Child()
    }
}
