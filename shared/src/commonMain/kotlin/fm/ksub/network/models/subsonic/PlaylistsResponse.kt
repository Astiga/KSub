package fm.ksub.network.models.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PlaylistsResponse(
    @SerialName("playlist") val playlist: List<PlaylistEntry> = emptyList()
)
