package fm.ksub.ui.components

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fm.ksub.domain.models.Album
import fm.ksub.theme.borderRadiusMedium

/**
 * Album card component for display in grids or carousels.
 * Shows album art, title, and artist name.
 */
@Composable
fun AlbumCard(
    album: Album,
    modifier: Modifier = Modifier,
    width: Dp = 120.dp,
    imageSize: Dp = 104.dp
) {
    ItemCard(
        name = album.name,
        coverArtUrl = album.coverArtUrl,
        subtitle = album.artist,
        modifier = modifier,
        width = width,
        imageSize = imageSize,
        imageShape = RoundedCornerShape(borderRadiusMedium),
        fallbackContent = {
            Icon(
                imageVector = Icons.Default.Album,
                contentDescription = album.name,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(imageSize)
            )
        }
    )
}
