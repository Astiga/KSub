package fm.ksub.domain.usecases

import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_fetch_artists
import fm.ksub.domain.models.Artist
import kotlinx.coroutines.flow.StateFlow

interface ArtistListUseCase {
    val artistListState: StateFlow<EntityListState<Artist, Unit>>

    /**
     * First page. Carousel passes limit=30; full list passes the page size (100).
     */
    suspend fun fetchArtists(limit: Int = FULL_LIST_PAGE_SIZE)

    /**
     * Next page appended; no-op when there is nothing more.
     */
    suspend fun fetchMoreArtists()

    /**
     * Gets artists synchronously from cache if available.
     */
    fun getCachedArtists(): List<Artist>?

    companion object {
        val ERROR_FETCH_FAILED = Res.string.error_fetch_artists
        const val FULL_LIST_PAGE_SIZE = 100
    }
}
