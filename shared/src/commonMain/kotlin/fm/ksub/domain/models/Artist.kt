package fm.ksub.domain.models

/**
 * Fields common to an artist summary and its detailed form.
 */
interface ArtistInfo {
    val id: String
    val name: String
    val coverArtUrl: String?
    val albumCount: Int?
}

data class Artist(
    override val id: String,
    override val name: String,
    override val coverArtUrl: String? = null,
    override val albumCount: Int? = null
) : ArtistInfo
