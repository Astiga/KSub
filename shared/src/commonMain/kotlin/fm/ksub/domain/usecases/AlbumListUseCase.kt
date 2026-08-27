package fm.ksub.domain.usecases

import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_fetch_albums
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.AlbumSortType
import kotlinx.coroutines.flow.StateFlow

interface AlbumListUseCase {
    val albumListState: StateFlow<EntityListState<Album, AlbumSortType>>

    /**
     * Fetches albums with the specified sort type.
     * Updates albumListState with results.
     * @param sortType How to sort the albums
     * @param limit Maximum number of albums to fetch
     */
    suspend fun fetchAlbums(sortType: AlbumSortType, limit: Int = 30)

    /**
     * Fetches the next page of albums for the current sort type and appends them to the
     * already-loaded list. No-op when there are no more albums to load.
     */
    suspend fun fetchMoreAlbums()

    /**
     * Fetches albums for a specific artist.
     * @param artistId The ID of the artist
     */
    suspend fun fetchAlbumsByArtist(artistId: String)

    companion object {
        val ERROR_FETCH_FAILED = Res.string.error_fetch_albums
    }
}
