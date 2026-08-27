package fm.ksub.network.search

import fm.ksub.network.models.subsonic.SearchArtist

interface SearchApi {
    /** Empty-query search3, artists only (albumCount/songCount forced to 0). */
    suspend fun searchArtists(query: String = "", artistCount: Int, artistOffset: Int = 0): Result<List<SearchArtist>>
    suspend fun createCoverArtUrl(coverArtId: String): String
}
