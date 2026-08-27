package fm.ksub.domain.usecases

import fm.ksub.domain.models.Artist
import fm.ksub.network.models.subsonic.SearchArtist
import fm.ksub.network.search.SearchApi
import fm.ksub.domain.usecases.paging.PagedListLoader
import kotlinx.coroutines.flow.StateFlow

class ArtistListUseCaseImpl(
    private val searchApi: SearchApi,
    cache: EntityListCache<Artist>
) : ArtistListUseCase {

    private val loader = PagedListLoader<Artist>(cache, ArtistListUseCase.ERROR_FETCH_FAILED)
    override val artistListState: StateFlow<EntityListState<Artist, Unit>> = loader.state

    override suspend fun fetchArtists(limit: Int) =
        // Empty-query search3 encodes artist ids from the name, so same-named rows can arrive
        // as duplicate ids within a page or across page boundaries; dedup by id.
        loader.load(CACHE_KEY, pageSize = limit, identity = { it.id }) { offset, l ->
            searchApi.searchArtists(artistCount = l, artistOffset = offset)
                .map { page -> page.map { it.toDomain() } }
        }

    override suspend fun fetchMoreArtists() = loader.loadMore()

    override fun getCachedArtists(): List<Artist>? = loader.cachedComplete(CACHE_KEY)

    private suspend fun SearchArtist.toDomain() = Artist(
        id = id,
        name = name,
        coverArtUrl = coverArt?.let { searchApi.createCoverArtUrl(it) }
    )

    companion object { private const val CACHE_KEY = "artists_az" }
}
