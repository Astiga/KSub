package fm.ksub.network.album

import fm.ksub.network.models.subsonic.AlbumID3
import fm.ksub.network.models.subsonic.AlbumWithSongsID3

interface AlbumApi {
    /**
     * Fetches details for a specific album including tracks.
     * @param id The album ID
     * @return Album details or failure
     */
    suspend fun getAlbum(id: String): Result<AlbumWithSongsID3>

    /**
     * Fetches albums from the server using getAlbumList2 (ID3 tag-based).
     * @param type Sort type: "newest", "alphabeticalByName", "recent"
     * @param size Number of albums to fetch (default 30)
     * @param offset Pagination offset (default 0)
     * @return List of albums or empty list on failure
     */
    suspend fun getAlbumList2(
        type: String,
        size: Int = 30,
        offset: Int = 0
    ): Result<List<AlbumID3>>

    /**
     * Creates a cover art URL for the given cover art ID.
     */
    suspend fun createCoverArtUrl(coverArtId: String): String

    /**
     * Creates a streaming URL for the given track ID.
     */
    suspend fun createStreamLink(id: String, maxBitRate: String = "320", endpoint: String = "stream"): String
}
