package fm.ksub.network.browser

import fm.ksub.network.models.subsonic.*
import fm.ksub.network.ApiConstants.Endpoints.GET_INDEXES
import fm.ksub.network.ApiConstants.Endpoints.GET_MUSIC_DIRECTORY
import fm.ksub.network.ApiConstants.Endpoints.GET_MUSIC_FOLDERS
import fm.ksub.utils.BaseApi

class BrowserApiImpl(private val baseApi: BaseApi) : BrowserApi {

    override suspend fun getMusicFolders(): Result<List<MusicFolder?>> {
        return baseApi.makeApiRequest<MusicFolders>(GET_MUSIC_FOLDERS).fold(onSuccess = {
            Result.success(it.subsonicResponse.data?.musicFolder ?: emptyList())
        }, onFailure = {
            Result.failure(it)
        })
    }

    override suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>> {
        return baseApi.makeApiRequest(GET_INDEXES)
    }

    override suspend fun getMusicDirectory(id: String): Result<Directory> {
        return baseApi.makeApiRequest<Directory>(
            endpoint = GET_MUSIC_DIRECTORY,
            additionalParams = mapOf("id" to id)
        ).fold(onSuccess = { response ->
            val directory = response.subsonicResponse.data
            if (directory != null) {
                val updatedDirectory = directory.copy(
                    child = directory.child?.map { child ->
                        if (child != null && child.id != null) {
                            child.copy(
                                streamingLink = if (child.isDir != true) createStreamLink(child.id, "320", "stream") else null,
                                coverArt = child.coverArt?.let { createArtUrl(child.coverArt) }
                            )
                        } else {
                            child
                        }
                    })
                Result.success(updatedDirectory)
            } else {
                Result.failure(Exception("Directory not found"))
            }
        }, onFailure = {
            Result.failure(it)
        })
    }

    override suspend fun createStreamLink(
        id: String, maxBitRate: String, endpoint: String
    ): String {
        return baseApi.createStreamUrl(id, maxBitRate, endpoint)
    }

    override suspend fun createArtUrl(id: String): String {
        return baseApi.createArtUrl(id)
    }

}
