package fm.ksub.network.models.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

typealias PlaylistResponse = SubsonicResponse<PlaylistWithEntries?>

@Serializable
data class PlaylistWithEntries(
    val id: String,
    val name: String,
    val coverArt: String? = null,
    val songCount: Int? = null,
    val duration: Int? = null,
    val owner: String? = null,
    @SerialName("entry") val entry: List<MusicDirectoryChild> = emptyList()
)
