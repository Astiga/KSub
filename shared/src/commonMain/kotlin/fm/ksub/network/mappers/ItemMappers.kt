package fm.ksub.network.mappers

import fm.ksub.domain.models.TrackItem
import fm.ksub.domain.models.Track
import fm.ksub.network.models.subsonic.Child
import fm.ksub.network.models.subsonic.MusicDirectoryChild

/**
 * Extract file format from suffix or contentType, with fallback to mp3
 */
private fun determineFileType(suffix: String?, contentType: String?): String {
    return when {
        !suffix.isNullOrBlank() -> suffix
        !contentType.isNullOrBlank() -> {
            // Extract format from contentType like "audio/x-flac" -> "flac"
            contentType.substringAfter("audio/", "")
                .substringAfter("x-", "") // Handle "audio/x-flac" format
                .takeIf { it.isNotBlank() } ?: "mp3"
        }
        else -> "mp3" // fallback
    }
}

fun Track.toTrackItem(): TrackItem {
    // Convert duration from seconds to formatted time
    val minutes = duration / 60
    val remainingSeconds = duration % 60
    val formattedDuration = "$minutes:${remainingSeconds.toString().padStart(2, '0')}"

    return TrackItem(
        id = id,
        name = title,
        artists = listOf(TrackItem.Artist(name = artist ?: "")),
        albumImageUrl = coverArtUrl ?: "",
        previewUrl = streamUrl ?: id, // Use streamUrl if available, fall back to id
        duration = formattedDuration,
        fileType = suffix,
        album = album ?: "",
        publishDate = year?.toString() ?: ""
    )
}

fun Child.toDomain(streamLink: String): TrackItem {
    val id = this.id ?: ""
    val name = this.title ?: ""
    val artist = this.artist ?: ""
    val albumImageUrl = this.coverArt ?: ""

    // Use common format detection function
    val fileType = determineFileType(this.suffix, this.contentType)

    return TrackItem(
        id = id,
        name = name,
        artists = listOf(TrackItem.Artist(name = artist)),
        albumImageUrl = albumImageUrl,
        previewUrl = streamLink,
        duration = this.duration ?: "00:00:00",
        fileType = fileType,
        album = this.album ?: "",
        publishDate = ""
    )
}

fun MusicDirectoryChild.toDomain(): TrackItem {
    val id = this.id ?: ""
    val name = this.title ?: ""
    val artist = this.artist ?: ""
    val albumImageUrl = this.coverArt ?: ""

    // Use common format detection function
    val fileType = determineFileType(this.suffix, this.contentType)

    // Convert duration from seconds string to formatted time
    val formattedDuration = this.duration?.let { durationSeconds ->
        try {
            val seconds = durationSeconds.toInt()
            val minutes = seconds / 60
            val remainingSeconds = seconds % 60
            "$minutes:${remainingSeconds.toString().padStart(2, '0')}"
        } catch (e: NumberFormatException) {
            "00:00"
        }
    } ?: "00:00"

    return TrackItem(
        id = id,
        name = name,
        artists = listOf(TrackItem.Artist(name = artist)),
        albumImageUrl = albumImageUrl,
        previewUrl = streamingLink ?: id, // Use the provided stream link or fall back to ID
        duration = formattedDuration,
        fileType = fileType,
        album = this.album ?: "",
        publishDate = this.year ?: ""
    )
}
