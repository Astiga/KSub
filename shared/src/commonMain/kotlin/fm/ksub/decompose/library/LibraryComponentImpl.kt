package fm.ksub.decompose.library

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import fm.ksub.ui.library.LibraryViewModel
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.domain.models.Playlist
import fm.ksub.domain.usecases.AlbumListUseCase
import fm.ksub.domain.usecases.ArtistListUseCase
import fm.ksub.domain.usecases.BrowserNavigationUseCase
import fm.ksub.domain.usecases.PlaylistListUseCase
import fm.ksub.network.models.subsonic.MusicFolder

/**
 * Implementation of LibraryComponent
 */
class LibraryComponentImpl(
    componentContext: ComponentContext,
    browserNavigationUseCase: BrowserNavigationUseCase,
    albumListUseCase: AlbumListUseCase,
    artistListUseCase: ArtistListUseCase,
    playlistListUseCase: PlaylistListUseCase,
    private val output: (LibraryComponent.Output) -> Unit
) : LibraryComponent, ComponentContext by componentContext {

    override val viewModel: LibraryViewModel = instanceKeeper.getOrCreate {
        LibraryViewModel(browserNavigationUseCase, albumListUseCase, artistListUseCase, playlistListUseCase)
    }

    /**
     * Navigate to BrowseScreen at root level
     */
    override fun onBrowseAllMusicFoldersClick() {
        output(LibraryComponent.Output.NavigateToBrowseRoot)
    }

    /**
     * Navigate to BrowseScreen filtered to specific music folder
     */
    override fun onMusicFolderClick(musicFolder: MusicFolder) {
        output(LibraryComponent.Output.NavigateToBrowseMusicFolder(musicFolder))
    }

    /**
     * Navigate to AlbumList screen with specified sort
     */
    override fun onSeeAllArtistsClick() {
        output(LibraryComponent.Output.NavigateToArtistList)
    }

    override fun onSeeAllAlbumsClick(sortType: AlbumSortType) {
        output(LibraryComponent.Output.NavigateToAlbumList(sortType))
    }

    /**
     * Navigate to AlbumDetail screen
     */
    override fun onAlbumClick(album: fm.ksub.domain.models.Album) {
        output(LibraryComponent.Output.NavigateToAlbumDetail(album))
    }

    override fun onArtistClick(artist: fm.ksub.domain.models.Artist) {
        output(LibraryComponent.Output.NavigateToArtistDetail(artist))
    }

    override fun onSeeAllPlaylistsClick() {
        output(LibraryComponent.Output.NavigateToPlaylistList)
    }

    override fun onPlaylistClick(playlist: Playlist) {
        output(LibraryComponent.Output.NavigateToPlaylistDetail(playlist))
    }

    /**
     * Handle logout
     */
    override fun onLogout() {
        output(LibraryComponent.Output.OnLogout)
    }
}
