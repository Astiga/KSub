package fm.ksub.network.artist

import fm.ksub.network.models.subsonic.ArtistWithAlbumsID3

interface ArtistApi {
    /**
     * Fetches artist details from the server using getArtist.
     * @param id The artist ID
     * @return Artist details or failure
     */
    suspend fun getArtist(id: String): Result<ArtistWithAlbumsID3>

    /**
     * Creates a cover art URL for the given cover art ID.
     */
    suspend fun createCoverArtUrl(coverArtId: String): String
}
