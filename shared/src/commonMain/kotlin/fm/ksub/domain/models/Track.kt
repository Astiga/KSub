package fm.ksub.domain.models

/**
 * Domain model representing a music track.
 */
data class Track(
    val id: String,
    val title: String,
    val album: String?,
    val artist: String?,
    val artistId: String? = null,
    val track: Int?,
    val year: Int?,
    val genre: String?,
    val size: Long,
    val contentType: String,
    val suffix: String,
    val duration: Int,
    val bitRate: Int,
    val path: String,
    val streamUrl: String?,
    val coverArtUrl: String?
)
