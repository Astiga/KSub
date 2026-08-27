package fm.ksub.network.playlist

import fm.ksub.network.models.subsonic.PlaylistEntry
import fm.ksub.network.models.subsonic.PlaylistWithEntries

interface PlaylistApi {
    /**
     * Fetches playlists from the server using getPlaylists.
     * @return List of playlist entries or failure
     */
    suspend fun getPlaylists(): Result<List<PlaylistEntry>>

    /**
     * Fetches a single playlist with its tracks.
     * @return PlaylistWithEntries or failure
     */
    suspend fun getPlaylist(id: String): Result<PlaylistWithEntries>

    /**
     * Creates a cover art URL for the given cover art ID.
     */
    suspend fun createCoverArtUrl(coverArtId: String): String
}
