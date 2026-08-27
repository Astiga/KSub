package fm.ksub.ui.library

import fm.ksub.ui.common.UiText
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.Artist
import fm.ksub.domain.models.Playlist
import fm.ksub.network.models.subsonic.MusicFolder

data class CarouselState<T>(
    val items: List<T> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiText? = null
)

/**
 * State for the Library screen.
 * Uses CarouselState<T> to allow each carousel to load independently.
 * Each carousel has its own loading/error state so they don't block each other.
 */
data class LibraryState(
    val musicFolders: CarouselState<MusicFolder> = CarouselState(),
    val albumsAz: CarouselState<Album> = CarouselState(),
    val artistsAz: CarouselState<Artist> = CarouselState(),
    val playlistsAz: CarouselState<Playlist> = CarouselState()
)
