package fm.ksub.player.notification

/**
 * MediaItem class to hold metadata for audio tracks
 */
data class MediaItem(
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val pathSource: String
)