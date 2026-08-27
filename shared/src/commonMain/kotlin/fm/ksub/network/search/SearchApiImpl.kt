package fm.ksub.network.search

import fm.ksub.network.ApiConstants.Endpoints.SEARCH3
import fm.ksub.network.models.subsonic.SearchResult3
import fm.ksub.utils.BaseApi

class SearchApiImpl(private val baseApi: BaseApi) : SearchApi {
    override suspend fun searchArtists(query: String, artistCount: Int, artistOffset: Int) =
        baseApi.makeApiRequest<SearchResult3>(
            endpoint = SEARCH3,
            additionalParams = mapOf(
                "query" to query,
                "artistCount" to artistCount.toString(),
                "artistOffset" to artistOffset.toString(),
                "albumCount" to "0",
                "songCount" to "0"
            )
        ).fold(
            onSuccess = { Result.success(it.subsonicResponse.data?.artist ?: emptyList()) },
            onFailure = { Result.failure(it) }
        )

    override suspend fun createCoverArtUrl(coverArtId: String) = baseApi.createArtUrl(coverArtId)
}
