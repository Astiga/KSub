package fm.ksub.decompose.library

import fm.ksub.ui.library.LibraryViewModel
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.domain.models.Playlist
import fm.ksub.network.models.subsonic.MusicFolder

/**
 * Component for the Library screen
 */
interface LibraryComponent {
    val viewModel: LibraryViewModel

    /**
     * Navigate to BrowseScreen at root level
     */
    fun onBrowseAllMusicFoldersClick()

    /**
     * Navigate to BrowseScreen filtered to specific music folder
     */
    fun onMusicFolderClick(musicFolder: MusicFolder)

    /**
     * Navigate to AlbumList screen with specified sort
     */
    fun onSeeAllAlbumsClick(sortType: AlbumSortType)
    fun onSeeAllArtistsClick()

    /**
     * Navigate to AlbumDetail screen
     */
    fun onAlbumClick(album: fm.ksub.domain.models.Album)
    fun onArtistClick(artist: fm.ksub.domain.models.Artist)

    /**
     * Navigate to playlist list or show coming soon for playlist detail
     */
    fun onSeeAllPlaylistsClick()
    fun onPlaylistClick(playlist: Playlist)

    /**
     * Handle logout
     */
    fun onLogout()

    /**
     * Output events from the Library component
     */
    sealed class Output {
        /** Navigate to BrowseScreen at root level (all music folders) */
        data object NavigateToBrowseRoot : Output()

        /** Navigate to BrowseScreen filtered to specific music folder */
        data class NavigateToBrowseMusicFolder(val musicFolder: MusicFolder) : Output()

        /** Navigate to full Album List screen */
        data class NavigateToAlbumList(val sortType: AlbumSortType) : Output()
        data object NavigateToArtistList : Output()

        /** Navigate to Album Detail screen */
        data class NavigateToAlbumDetail(val album: fm.ksub.domain.models.Album) : Output()
        data class NavigateToArtistDetail(val artist: fm.ksub.domain.models.Artist) : Output()

        /** Navigate to full Playlist List screen */
        data object NavigateToPlaylistList : Output()

        /** Navigate to playlist detail */
        data class NavigateToPlaylistDetail(val playlist: Playlist) : Output()

        /** User requested logout */
        data object OnLogout : Output()
    }
}
