package fm.ksub.network.album

import fm.ksub.network.ApiConstants.Endpoints.GET_ALBUM
import fm.ksub.network.ApiConstants.Endpoints.GET_ALBUM_LIST_2
import fm.ksub.network.models.subsonic.AlbumID3
import fm.ksub.network.models.subsonic.AlbumList2
import fm.ksub.network.models.subsonic.AlbumWithSongsID3
import fm.ksub.utils.BaseApi

class AlbumApiImpl(private val baseApi: BaseApi) : AlbumApi {

    override suspend fun getAlbum(id: String): Result<AlbumWithSongsID3> {
        return baseApi.makeApiRequest<AlbumWithSongsID3>(
            endpoint = GET_ALBUM,
            additionalParams = mapOf("id" to id)
        ).fold(
            onSuccess = { response ->
                val album = response.subsonicResponse.data
                if (album != null) {
                    val updatedAlbum = album.copy(
                        song = album.song.map { song ->
                            if (song.id != null) {
                                song.copy(
                                    streamingLink = createStreamLink(song.id),
                                    coverArt = song.coverArt?.let { createCoverArtUrl(it) }
                                )
                            } else {
                                song
                            }
                        }
                    )
                    Result.success(updatedAlbum)
                } else {
                    Result.failure(Exception("Album not found"))
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    override suspend fun getAlbumList2(
        type: String,
        size: Int,
        offset: Int
    ): Result<List<AlbumID3>> {
        return baseApi.makeApiRequest<AlbumList2>(
            endpoint = GET_ALBUM_LIST_2,
            additionalParams = mapOf(
                "type" to type,
                "size" to size.toString(),
                "offset" to offset.toString()
            )
        ).fold(
            onSuccess = { response ->
                Result.success(response.subsonicResponse.data?.album ?: emptyList())
            },
            onFailure = { Result.failure(it) }
        )
    }

    override suspend fun createCoverArtUrl(coverArtId: String): String {
        return baseApi.createArtUrl(coverArtId)
    }

    override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
        return baseApi.createStreamUrl(id, maxBitRate, endpoint)
    }
}
