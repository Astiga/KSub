package fm.ksub.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fm.ksub.brand.BrandConfig
import fm.ksub.brand.coverArtPlaceholderForScheme
import fm.ksub.domain.models.Playlist
import fm.ksub.theme.borderRadiusMedium
import fm.ksub.util.formatDuration
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

/**
 * Playlist card component for display in grids or carousels.
 * Shows playlist cover art, name, and subtitle (song count and/or duration).
 */
@Composable
fun PlaylistCard(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    width: Dp = 120.dp,
    imageSize: Dp = 104.dp
) {
    val subtitle = buildPlaylistSubtitle(playlist.songCount, playlist.duration)
    val coverArtPlaceholder = koinInject<BrandConfig>().coverArtPlaceholderForScheme()

    ItemCard(
        name = playlist.name,
        coverArtUrl = playlist.coverArtUrl,
        subtitle = subtitle,
        modifier = modifier,
        width = width,
        imageSize = imageSize,
        imageShape = RoundedCornerShape(borderRadiusMedium),
        fallbackContent = {
            Image(
                painter = painterResource(coverArtPlaceholder),
                contentDescription = playlist.name,
                modifier = Modifier
                    .size(imageSize)
                    .clip(RoundedCornerShape(borderRadiusMedium)),
                contentScale = ContentScale.Crop
            )
        }
    )
}

private fun buildPlaylistSubtitle(songCount: Int, duration: Int): String? {
    val songPart = if (songCount > 0) "$songCount songs" else null
    val durationPart = if (duration > 0) formatDuration(duration) else null
    return when {
        songPart != null && durationPart != null -> "$songPart - $durationPart"
        songPart != null -> songPart
        durationPart != null -> durationPart
        else -> null
    }
}
