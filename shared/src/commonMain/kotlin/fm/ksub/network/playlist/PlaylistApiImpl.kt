package fm.ksub.network.playlist

import fm.ksub.network.ApiConstants.Endpoints.GET_PLAYLIST
import fm.ksub.network.ApiConstants.Endpoints.GET_PLAYLISTS
import fm.ksub.network.models.subsonic.PlaylistEntry
import fm.ksub.network.models.subsonic.PlaylistWithEntries
import fm.ksub.network.models.subsonic.PlaylistsResponse
import fm.ksub.utils.BaseApi

class PlaylistApiImpl(private val baseApi: BaseApi) : PlaylistApi {

    override suspend fun getPlaylists(): Result<List<PlaylistEntry>> {
        return baseApi.makeApiRequest<PlaylistsResponse>(GET_PLAYLISTS).fold(
            onSuccess = { response ->
                Result.success(response.subsonicResponse.data?.playlist ?: emptyList())
            },
            onFailure = { Result.failure(it) }
        )
    }

    override suspend fun getPlaylist(id: String): Result<PlaylistWithEntries> {
        return baseApi.makeApiRequest<PlaylistWithEntries>(
            endpoint = GET_PLAYLIST,
            additionalParams = mapOf("id" to id)
        ).fold(
            onSuccess = { response ->
                val playlist = response.subsonicResponse.data
                if (playlist != null) {
                    val updatedPlaylist = playlist.copy(
                        entry = playlist.entry.map { song ->
                            if (song.id != null) {
                                song.copy(
                                    streamingLink = baseApi.createStreamUrl(song.id, "320", "stream"),
                                    coverArt = song.coverArt?.let { baseApi.createArtUrl(it) }
                                )
                            } else {
                                song
                            }
                        }
                    )
                    Result.success(updatedPlaylist)
                } else {
                    Result.failure(Exception("Playlist not found"))
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    override suspend fun createCoverArtUrl(coverArtId: String): String {
        return baseApi.createArtUrl(coverArtId)
    }
}
