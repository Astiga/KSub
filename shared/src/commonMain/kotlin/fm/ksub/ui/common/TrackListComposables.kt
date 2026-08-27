package fm.ksub.ui.common

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seiko.imageloader.rememberImagePainter
import fm.ksub.brand.BrandConfig
import fm.ksub.brand.coverArtPlaceholderForScheme
import fm.ksub.domain.models.Track
import fm.ksub.theme.*
import fm.ksub.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Shared track list item composable for album and playlist detail screens.
 *
 * @param track The track to display.
 * @param index The display index (e.g. track number for albums, 1-based position for playlists).
 * @param isCurrentlyPlaying Whether this track is currently playing.
 * @param showArtist Whether to show the artist name below the title.
 * @param onArtistClick Optional callback when artist name is clicked (requires artistId on track).
 * @param onClick Callback when the track row is clicked.
 */
@Composable
fun TrackListItem(
    track: Track,
    index: String,
    isCurrentlyPlaying: Boolean,
    showArtist: Boolean = false,
    onArtistClick: ((artistId: String) -> Unit)? = null,
    onClick: () -> Unit
) {
    val backgroundColor = if (isCurrentlyPlaying) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    // Matched foreground for primaryContainer. The playing title was once painted `primary` — the
    // accent on its own container, readable only because that container is translucent. The matched
    // role is correct in both light and dark, and any brand pinning its own palette shifts with it.
    val titleColor = if (isCurrentlyPlaying) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(borderRadiusXLarge))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Index column
        Text(
            text = index,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            fontSize = 14.sp,
            modifier = Modifier.width(32.dp)
        )

        // Title and optional artist
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = titleColor,
                fontSize = 14.sp,
                fontWeight = if (isCurrentlyPlaying) FontWeight.Bold else FontWeight.Normal
            )
            if (showArtist && !track.artist.isNullOrEmpty()) {
                val artistId = track.artistId
                if (artistId != null && onArtistClick != null) {
                    Text(
                        text = track.artist,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { onArtistClick(artistId) }
                    )
                } else {
                    Text(
                        text = track.artist,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Duration
        val minutes = track.duration / 60
        val seconds = track.duration % 60
        val formattedDuration = "$minutes:${seconds.toString().padStart(2, '0')}"

        Text(
            text = formattedDuration,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            fontSize = 14.sp
        )
    }
}

/**
 * Shared detail header composable for album and playlist detail screens.
 */
@Composable
fun DetailHeader(
    coverArtUrl: String?,
    title: String,
    metadataText: String,
    placeholderIcon: ImageVector,
    playAllLabel: String,
    addToQueueLabel: String,
    onPlayAll: () -> Unit,
    onAddToQueue: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Cover Art
        if (!coverArtUrl.isNullOrEmpty()) {
            val coverArtPlaceholder = koinInject<BrandConfig>().coverArtPlaceholderForScheme()
            val artPainter = rememberImagePainter(
                url = coverArtUrl,
                placeholderPainter = { painterResource(coverArtPlaceholder) },
                errorPainter = { painterResource(coverArtPlaceholder) }
            )
            Image(
                painter = artPainter,
                contentDescription = title,
                modifier = Modifier
                    .size(200.dp)
                    .shadow(4.dp, RoundedCornerShape(borderRadiusMedium))
                    .clip(RoundedCornerShape(borderRadiusMedium)),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                imageVector = placeholderIcon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(200.dp)
            )
        }

        Spacer(modifier = Modifier.height(spacingLarge))

        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = metadataText,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(spacingLarge))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Button(
                onClick = onPlayAll,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.height(48.dp).widthIn(min = 140.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(playAllLabel, color = MaterialTheme.colorScheme.onPrimary)
            }

            Spacer(modifier = Modifier.width(spacingMedium))

            Button(
                onClick = onAddToQueue,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.height(48.dp).widthIn(min = 140.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(8.dp))
                Text(addToQueueLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(spacingLarge))
    }
}

/**
 * Shared error view for detail screens.
 */
@Composable
fun DetailErrorView(message: UiText?, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message?.resolve() ?: stringResource(Res.string.error_unknown), color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(spacingMedium))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Text(stringResource(Res.string.retry), color = MaterialTheme.colorScheme.onSecondary)
        }
    }
}
