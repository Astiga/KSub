package fm.ksub.network.models.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GetIndexes(
    @SerialName("shortcut")
    val shortcut: List<Shortcut?>?= emptyList(),
    @SerialName("index")
    val index: List<Index?>?,
    @SerialName("child")
    val child: List<Child>?,
    @SerialName("lastModified")
    val lastModified: String? = null,
    @SerialName("ignoredArticles")
    val ignoredArticles: String? = null
)

@Serializable
data class Shortcut(
    @SerialName("id")
    val id: String? = null,
    @SerialName("name")
    val name: String? = null
)

@Serializable
data class Index(
    @SerialName("artist")
    val artist: List<Artist?>?,
    @SerialName("name")
    val name: String? = null
)

@Serializable
data class Artist(
    @SerialName("id")
    val id: String? = null,
    @SerialName("name")
    val name: String? = null,
    @SerialName("starred")
    val starred: String? = null
)

@Serializable
data class Child(
    @SerialName("id")
    val id: String? = null,
    @SerialName("parent")
    val parent: String? = null,
    @SerialName("title")
    val title: String? = null,
    @SerialName("isDir")
    val isDir: String? = null,
    @SerialName("album")
    val album: String? = null,
    @SerialName("artist")
    val artist: String? = null,
    @SerialName("track")
    val track: String? = null,
    @SerialName("year")
    val year: String? = null,
    @SerialName("genre")
    val genre: String? = null,
    @SerialName("coverArt")
    val coverArt: String? = null,
    @SerialName("size")
    val size: String? = null,
    @SerialName("contentType")
    val contentType: String? = null,
    @SerialName("suffix")
    val suffix: String? = null,
    @SerialName("duration")
    val duration: String? = null,
    @SerialName("bitRate")
    val bitRate: String? = null,
    @SerialName("path")
    val path: String? = null,
    @SerialName("transcodedContentType")
    val transcodedContentType: String? = null,
    @SerialName("transcodedSuffix")
    val transcodedSuffix: String? = null
)