package fm.ksub.domain.usecases

import fm.ksub.domain.models.Album
import fm.ksub.domain.models.AlbumDetail
import fm.ksub.domain.models.Track
import fm.ksub.network.album.AlbumApi

class AlbumDetailUseCaseImpl(
    private val albumApi: AlbumApi
) : AlbumDetailUseCase {

    override suspend fun getAlbum(albumId: String): Result<AlbumDetail> {
        return albumApi.getAlbum(albumId).map { networkAlbum ->
            AlbumDetail(
                album = Album(
                    id = networkAlbum.id,
                    name = networkAlbum.name,
                    artist = networkAlbum.artist,
                    artistId = networkAlbum.artistId,
                    coverArtUrl = networkAlbum.coverArt?.let { albumApi.createCoverArtUrl(it) },
                    songCount = networkAlbum.songCount ?: networkAlbum.song.size,
                    duration = networkAlbum.duration ?: networkAlbum.song.sumOf { it.duration?.toIntOrNull() ?: 0 },
                    created = networkAlbum.created,
                    year = networkAlbum.year,
                    genre = networkAlbum.genre
                ),
                tracks = networkAlbum.song.map { child ->
                    Track(
                        id = child.id ?: "",
                        title = child.title ?: "",
                        album = child.album,
                        artist = child.artist,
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
                        coverArtUrl = child.coverArt?.let { albumApi.createCoverArtUrl(it) }
                    )
                }
            )
        }
    }
}