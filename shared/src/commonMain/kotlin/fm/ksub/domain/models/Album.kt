package fm.ksub.domain.models

/**
 * Fields common to an album summary and its detailed form.
 */
interface AlbumInfo {
    val id: String
    val name: String
    val artist: String?
    val artistId: String?
    val coverArtUrl: String?  // Full URL for cover art (not just ID)
    val songCount: Int
    val duration: Int         // Total duration in seconds
    val created: String?      // Use `String` for dates in domain models, or use `kotlinx.datetime` for parsing/formatting.
    val year: Int?
    val genre: String?
}

/**
 * Domain model representing an album.
 * Decoupled from API response model.
 */
data class Album(
    override val id: String,
    override val name: String,
    override val artist: String?,
    override val artistId: String?,
    override val coverArtUrl: String?,
    override val songCount: Int,
    override val duration: Int,
    override val created: String?,
    override val year: Int?,
    override val genre: String?
) : AlbumInfo
