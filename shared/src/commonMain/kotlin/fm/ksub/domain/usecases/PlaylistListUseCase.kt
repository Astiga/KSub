package fm.ksub.domain.usecases

import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_fetch_playlists
import fm.ksub.domain.models.Playlist
import kotlinx.coroutines.flow.StateFlow

interface PlaylistListUseCase {
    val playlistListState: StateFlow<EntityListState<Playlist, Unit>>

    /**
     * Fetches playlists alphabetically.
     * Updates playlistListState with results.
     */
    suspend fun fetchPlaylists()

    companion object {
        val ERROR_FETCH_FAILED = Res.string.error_fetch_playlists
    }
}
