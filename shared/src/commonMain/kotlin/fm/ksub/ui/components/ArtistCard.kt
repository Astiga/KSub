package fm.ksub.ui.components

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fm.ksub.domain.models.Artist

/**
 * Artist card component for display in grids or carousels.
 * Shows artist image and name.
 */
@Composable
fun ArtistCard(
    artist: Artist,
    modifier: Modifier = Modifier,
    width: Dp = 120.dp,
    imageSize: Dp = 104.dp
) {
    ItemCard(
        name = artist.name,
        coverArtUrl = artist.coverArtUrl,
        subtitle = null,
        modifier = modifier,
        width = width,
        imageSize = imageSize,
        imageShape = CircleShape,
        fallbackContent = {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = artist.name,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .size(imageSize)
                    .clip(CircleShape)
                    // Hairline fill behind the fallback glyph — outlineVariant, not a foreground
                    // role at low alpha.
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    )
}
