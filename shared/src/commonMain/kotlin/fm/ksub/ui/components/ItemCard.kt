package fm.ksub.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seiko.imageloader.rememberImagePainter
import fm.ksub.brand.BrandConfig
import fm.ksub.brand.coverArtPlaceholderForScheme
import fm.ksub.theme.borderRadiusMedium
import fm.ksub.theme.spacingSmall
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

/**
 * Generic card composable for displaying a named item with cover art.
 * Used by AlbumCard, ArtistCard, and PlaylistCard.
 */
@Composable
fun ItemCard(
    name: String,
    coverArtUrl: String?,
    subtitle: String?,
    modifier: Modifier = Modifier,
    width: Dp = 120.dp,
    imageSize: Dp = 104.dp,
    imageShape: Shape = RoundedCornerShape(borderRadiusMedium),
    fallbackContent: @Composable () -> Unit
) {
    // Cover-art placeholder is brand-routed (proof slice): KSub -> generic icon, overlay -> logo.
    val coverArtPlaceholder = koinInject<BrandConfig>().coverArtPlaceholderForScheme()
    Column(
        modifier = modifier
            .width(width)
            .clip(RoundedCornerShape(borderRadiusMedium))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(spacingSmall),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!coverArtUrl.isNullOrEmpty()) {
            val painter = rememberImagePainter(
                url = coverArtUrl,
                placeholderPainter = { painterResource(coverArtPlaceholder) },
                errorPainter = { painterResource(coverArtPlaceholder) }
            )
            Image(
                painter = painter,
                contentDescription = name,
                modifier = Modifier
                    .size(imageSize)
                    .clip(imageShape),
                contentScale = ContentScale.Crop
            )
        } else {
            fallbackContent()
        }

        Spacer(modifier = Modifier.height(spacingSmall))

        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (!subtitle.isNullOrEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
