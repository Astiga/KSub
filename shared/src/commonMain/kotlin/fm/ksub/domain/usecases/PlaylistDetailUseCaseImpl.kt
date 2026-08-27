package fm.ksub.domain.usecases

import fm.ksub.domain.models.Playlist
import fm.ksub.domain.models.PlaylistDetail
import fm.ksub.domain.models.Track
import fm.ksub.network.playlist.PlaylistApi

class PlaylistDetailUseCaseImpl(
    private val playlistApi: PlaylistApi
) : PlaylistDetailUseCase {

    override suspend fun getPlaylist(playlistId: String): Result<PlaylistDetail> {
        return playlistApi.getPlaylist(playlistId).map { networkPlaylist ->
            PlaylistDetail(
                playlist = Playlist(
                    id = networkPlaylist.id,
                    name = networkPlaylist.name,
                    coverArtUrl = networkPlaylist.coverArt?.let { playlistApi.createCoverArtUrl(it) },
                    songCount = networkPlaylist.songCount ?: networkPlaylist.entry.size,
                    duration = networkPlaylist.duration ?: networkPlaylist.entry.sumOf { it.duration?.toIntOrNull() ?: 0 }
                ),
                tracks = networkPlaylist.entry.map { child ->
                    Track(
                        id = child.id ?: "",
                        title = child.title ?: "",
                        album = child.album,
                        artist = child.artist,
                        artistId = child.artistId,
                        track = child.track?.toIntOrNull(),
                        year = child.year?.toIntOrNull(),
                        genre = child.genre,
                        size = child.size?.toLongOrNull() ?: 0L,
                        contentType = child.contentType ?: "",
                        suffix = child.suffix ?: "",
                        duration = child.duration?.toIntOrNull() ?: 0,
                        bitRate = child.bitRate?.toIntOrNull() ?: 0,
                        path = child.path ?: "",
                        streamUrl = child.streamingLink,
                        coverArtUrl = child.coverArt
                    )
                }
            )
        }
    }
}
