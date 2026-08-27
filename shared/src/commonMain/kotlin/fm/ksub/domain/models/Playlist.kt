package fm.ksub.domain.models

/**
 * Fields common to a playlist summary and its detailed form.
 */
interface PlaylistInfo {
    val id: String
    val name: String
    val coverArtUrl: String?
    val songCount: Int
    val duration: Int   // Total duration in seconds
}

data class Playlist(
    override val id: String,
    override val name: String,
    override val coverArtUrl: String? = null,
    override val songCount: Int = 0,
    override val duration: Int = 0
) : PlaylistInfo
