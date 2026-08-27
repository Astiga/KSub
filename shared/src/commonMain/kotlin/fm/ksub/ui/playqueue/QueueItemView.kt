package fm.ksub.ui.playqueue

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.seiko.imageloader.rememberImagePainter
import fm.ksub.brand.BrandConfig
import fm.ksub.brand.coverArtPlaceholderForScheme
import fm.ksub.domain.models.TrackItem
import fm.ksub.theme.*
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueItemView(
    track: TrackItem,
    isCurrentTrack: Boolean,
    onRemove: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDragging: Boolean = false
) {

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant) // Opaque base layer
            .background( // Drag/current state overlay
                when {
                    isCurrentTrack -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    else -> Color.Transparent
                }
            )
            .clickable(enabled = !isDragging) { onClick() }
            .padding(spacingMedium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Album artwork
        val coverArtPlaceholder = koinInject<BrandConfig>().coverArtPlaceholderForScheme()
        val painter = rememberImagePainter(
            url = track.albumImageUrl,
            placeholderPainter = { painterResource(coverArtPlaceholder) },
            errorPainter = { painterResource(coverArtPlaceholder) }
        )

        Image(
            painter = painter,
            contentDescription = track.albumImageUrl,
            modifier = Modifier
                .size(listItemImageSize)
                .clip(RoundedCornerShape(borderRadiusSmall)),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(spacingSmall))

        // Track info
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = track.name,
                style = MaterialTheme.typography.bodyMedium,
                // Matched foreground for the translucent primaryContainer a brand may layer over
                // the row; previously `primary`, which only contrasted through luck.
                color = if (isCurrentTrack) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )

            Text(
                text = track.artists.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                maxLines = 1,
                modifier = Modifier.padding(top = spacingTiny)
            )
        }

        // Duration
        Text(
            text = track.duration,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }

}
