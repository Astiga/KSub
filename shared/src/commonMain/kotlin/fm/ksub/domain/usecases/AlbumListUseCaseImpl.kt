package fm.ksub.domain.usecases

import fm.ksub.domain.models.Album
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.domain.usecases.paging.PagedListLoader
import fm.ksub.network.album.AlbumApi
import fm.ksub.network.artist.ArtistApi
import fm.ksub.network.models.subsonic.AlbumID3
import kotlinx.coroutines.flow.StateFlow

class AlbumListUseCaseImpl(
    private val albumApi: AlbumApi,
    cache: EntityListCache<Album>,
    private val artistApi: ArtistApi
) : AlbumListUseCase {

    private val loader = PagedListLoader<Album>(cache, AlbumListUseCase.ERROR_FETCH_FAILED)
    override val albumListState: StateFlow<EntityListState<Album, AlbumSortType>> = loader.state

    override suspend fun fetchAlbums(sortType: AlbumSortType, limit: Int) =
        loader.load(createCacheKey(sortType), pageSize = limit) { offset, l ->
            albumApi.getAlbumList2(type = sortType.apiValue, size = l, offset = offset)
                .map { page -> page.map { it.toDomain() } }
        }

    override suspend fun fetchMoreAlbums() = loader.loadMore()

    override suspend fun fetchAlbumsByArtist(artistId: String) {
        artistApi.getArtist(artistId).onSuccess { artistWithAlbums ->
            loader.setComplete(cacheKey = null, items = artistWithAlbums.album.map { it.toDomain() })
        }.onFailure { loader.fail(it) }
    }

    private fun createCacheKey(sortType: AlbumSortType): String {
        return "albums_${sortType.apiValue}"
    }

    private suspend fun AlbumID3.toDomain(): Album {
        /* Generate full URLs in use case layer; keeps UI components simple and testable */
        val coverArtUrl = coverArt?.let { albumApi.createCoverArtUrl(it) }
        return Album(
            id = id,
            name = name,
            artist = artist,
            artistId = artistId,
            coverArtUrl = coverArtUrl,
            songCount = songCount ?: 0,
            duration = duration ?: 0,
            created = created,
            year = year,
            genre = genre
        )
    }
}
