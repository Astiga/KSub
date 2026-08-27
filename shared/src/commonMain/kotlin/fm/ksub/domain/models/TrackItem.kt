package fm.ksub.domain.models

import kotlinx.serialization.Serializable

@Serializable
data class TrackItem(
    val id: String,
    val name: String,
    val artists: List<Artist>,
    val albumImageUrl: String,
    val previewUrl: String,
    val duration: String,
    val fileType: String,
    val album: String,
    val publishDate: String,
) {
    @Serializable
    data class Artist(
        val name: String
    )
}
