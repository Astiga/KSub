package fm.ksub.network.models.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Use the generic SubsonicResponse instead of duplicating response fields
typealias MusicFoldersResponse = SubsonicResponse<MusicFolders?>

@Serializable
data class MusicFolders(
    @SerialName("musicFolder")
    val musicFolder: List<MusicFolder?>?
)

@Serializable
data class MusicFolder(
    @SerialName("id")
    val id: Int?,
    @SerialName("name")
    val name: String?
)