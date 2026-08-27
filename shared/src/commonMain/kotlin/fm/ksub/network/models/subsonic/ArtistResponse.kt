package fm.ksub.network.models.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Subsonic API response for getArtist.
 */
typealias ArtistResponse = SubsonicResponse<ArtistWithAlbumsID3?>

@Serializable
data class ArtistWithAlbumsID3(
    val id: String,
    val name: String,
    val coverArt: String? = null,
    val albumCount: Int? = null,
    val artistImageUrl: String? = null,
    @SerialName("album") val album: List<AlbumID3> = emptyList()
)
