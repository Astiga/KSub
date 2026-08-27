package fm.ksub.network.models.subsonic


import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Use the generic SubsonicResponse instead of duplicating response fields
typealias MusicDirectoryResponse = SubsonicResponse<Directory?>

@Serializable
data class Directory(
    @SerialName("child")
    val child: List<MusicDirectoryChild?>?,
    @SerialName("id")
    val id: String?,
    @SerialName("name")
    val name: String?
)

@Serializable
data class MusicDirectoryChild(
    @SerialName("artist")
    val artist: String? = null,
    @SerialName("artistId")
    val artistId: String? = null,
    @SerialName("album")
    val album: String? = null,
    @SerialName("albumId")
    val albumId: String? = null,
    @SerialName("coverArt")
    val coverArt: String? = null,
    @SerialName("id")
    val id: String? = null,
    @SerialName("isDir")
    val isDir: Boolean? = null,
    // Optional: Subsonic-compatible responses (e.g. playlist entries) may omit `parent`; it is not in
    // the Subsonic spec, so a missing field must not fail deserialization.
    @SerialName("parent")
    val parent: String? = null,
    @SerialName("title")
    val title: String? = null,
    @SerialName("genre")
    val genre: String? = null,
    @SerialName("size")
    val size: String? = null,
    @SerialName("contentType")
    val contentType: String? = null,
    @SerialName("suffix")
    val suffix: String? = null,
    @SerialName("duration")
    val duration: String? = null,
    @SerialName("path")
    val path: String? = null,
    @SerialName("type")
    val type: String? = null,
    @SerialName("bitRate")
    val bitRate: String? = null,
    @SerialName("created")
    val created: String? = null,
    @SerialName("year")
    val year: String? = null,
    @SerialName("track")
    val track: String? = null,
    val streamingLink: String? = null
)
