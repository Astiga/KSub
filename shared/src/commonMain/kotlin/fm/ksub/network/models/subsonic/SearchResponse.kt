package fm.ksub.network.models.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchResult3(
    // album/song intentionally omitted: we always request albumCount=0/songCount=0 (artists only).
    @SerialName("artist") val artist: List<SearchArtist>? = null
)

@Serializable
data class SearchArtist(
    val id: String,
    val name: String,
    val coverArt: String? = null
)
