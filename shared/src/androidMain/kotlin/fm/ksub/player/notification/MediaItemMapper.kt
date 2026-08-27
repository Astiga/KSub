package fm.ksub.player.notification

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import fm.ksub.domain.models.TrackItem

/**
 * Mapper to convert app's TrackItem to Media3's MediaItem
 */
fun TrackItem.toMediaItem(): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(name)
        .setArtist(artists.firstOrNull()?.name ?: "")
        .setArtworkUri(albumImageUrl.toUri())
        .setAlbumTitle(album)
        .build()

    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(previewUrl)
        .setMediaMetadata(metadata)
        .build()
}




/**
 * Mapper to convert app's TrackItem to notification MediaItem
 */
fun TrackItem.toNotificationMediaItem(): fm.ksub.player.notification.MediaItem {
    return fm.ksub.player.notification.MediaItem(
        title = name,
        artist = artists.firstOrNull()?.name ?: "",
        artworkUrl = albumImageUrl,
        pathSource = previewUrl
    )
}