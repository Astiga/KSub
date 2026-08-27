package fm.ksub.network.models.subsonic

import kotlinx.serialization.Serializable

@Serializable
data class PlaylistEntry(
    val id: String,
    val name: String,
    val coverArt: String? = null,
    val songCount: Int? = null,
    val owner: String? = null,
    val duration: Int? = null
)
