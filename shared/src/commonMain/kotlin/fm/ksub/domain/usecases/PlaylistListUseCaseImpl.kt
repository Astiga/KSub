package fm.ksub.domain.usecases

import fm.ksub.domain.models.Playlist
import fm.ksub.domain.usecases.paging.PagedListLoader
import fm.ksub.network.models.subsonic.PlaylistEntry
import fm.ksub.network.playlist.PlaylistApi
import kotlinx.coroutines.flow.StateFlow

class PlaylistListUseCaseImpl(
    private val playlistApi: PlaylistApi,
    cache: EntityListCache<Playlist>
) : PlaylistListUseCase {

    private val loader = PagedListLoader<Playlist>(cache, PlaylistListUseCase.ERROR_FETCH_FAILED)
    override val playlistListState: StateFlow<EntityListState<Playlist, Unit>> = loader.state

    override suspend fun fetchPlaylists() {
        // Playlists aren't paged: serve a complete cached run, otherwise fetch it all in one call.
        loader.cachedComplete(CACHE_KEY)?.let {
            loader.setComplete(CACHE_KEY, it)
            return
        }

        playlistApi.getPlaylists().onSuccess { entries ->
            val playlists = entries.map { it.toDomain() }.sortedBy { it.name.lowercase() }
            loader.setComplete(CACHE_KEY, playlists)
        }.onFailure { loader.fail(it) }
    }

    private suspend fun PlaylistEntry.toDomain(): Playlist {
        val coverArtUrl = coverArt?.let { playlistApi.createCoverArtUrl(it) }
        return Playlist(
            id = id,
            name = name,
            coverArtUrl = coverArtUrl,
            songCount = songCount ?: 0,
            duration = duration ?: 0
        )
    }

    companion object {
        private const val CACHE_KEY = "playlists_az"
    }
}
