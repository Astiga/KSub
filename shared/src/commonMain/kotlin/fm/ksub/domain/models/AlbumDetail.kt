package fm.ksub.domain.models

/**
 * Domain model representing detailed album information including tracks.
 * Album fields are delegated to [album], so `albumDetail.name` and friends read as before.
 */
data class AlbumDetail(
    val album: Album,
    val tracks: List<Track>
) : AlbumInfo by album
