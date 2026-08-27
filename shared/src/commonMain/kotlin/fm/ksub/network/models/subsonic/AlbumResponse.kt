package fm.ksub.network.models.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Subsonic API response for getAlbum.
 */
typealias AlbumResponse = SubsonicResponse<AlbumWithSongsID3?>

@Serializable
data class AlbumWithSongsID3(
    val id: String,
    val name: String,
    val artist: String? = null,
    val artistId: String? = null,
    val coverArt: String? = null,
    val songCount: Int? = null,
    val duration: Int? = null,
    val created: String? = null,
    val year: Int? = null,
    val genre: String? = null,
    @SerialName("song") val song: List<MusicDirectoryChild> = emptyList()
)
