package fm.ksub.network.artist

import fm.ksub.network.ApiConstants.Endpoints.GET_ARTIST
import fm.ksub.network.models.subsonic.ArtistWithAlbumsID3
import fm.ksub.utils.BaseApi

class ArtistApiImpl(private val baseApi: BaseApi) : ArtistApi {

    override suspend fun getArtist(id: String): Result<ArtistWithAlbumsID3> {
        return baseApi.makeApiRequest<ArtistWithAlbumsID3>(
            endpoint = GET_ARTIST,
            additionalParams = mapOf("id" to id)
        ).fold(
            onSuccess = { response ->
                val artist = response.subsonicResponse.data
                if (artist != null) {
                    Result.success(artist)
                } else {
                    Result.failure(Exception("Artist not found"))
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    override suspend fun createCoverArtUrl(coverArtId: String): String {
        return baseApi.createArtUrl(coverArtId)
    }
}
