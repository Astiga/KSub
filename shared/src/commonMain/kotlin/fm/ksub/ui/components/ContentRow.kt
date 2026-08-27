package fm.ksub.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.see_all
import fm.ksub.theme.spacingLarge
import fm.ksub.theme.spacingSmall
import org.jetbrains.compose.resources.stringResource

/**
 * Horizontal content row with section header and scrolling items
 *
 * This is a common pattern in music/media apps for displaying scrollable content sections.
 * Not to be confused with Material 3 Carousels which are for hero content.
 *
 * @param title Section title shown in header
 * @param items List of items to display
 * @param onSeeAllClick Callback when header is clicked (navigates to full list)
 * @param onItemClick Callback when an item is clicked
 * @param itemContent Composable to render each item
 * @param emptyStateMessage Optional message to show when items list is empty
 */
@Composable
fun <T> ContentRow(
    title: String,
    items: List<T>,
    onSeeAllClick: () -> Unit,
    onItemClick: (T) -> Unit,
    itemContent: @Composable (T) -> Unit,
    contentHeight: androidx.compose.ui.unit.Dp = 120.dp,
    modifier: Modifier = Modifier,
    emptyStateMessage: String? = null
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // Header: Title with chevron (clickable for "See All")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clickable(onClick = onSeeAllClick)
                .padding(horizontal = spacingSmall),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(Res.string.see_all, title),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        // Content area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(contentHeight)
        ) {
            if (items.isEmpty() && emptyStateMessage != null) {
                // Empty state
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emptyStateMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            } else {
                // Horizontal scrolling items
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(spacingSmall),
                    contentPadding = PaddingValues(horizontal = spacingSmall),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items = items, key = { item -> item.hashCode() }) { item ->
                        Box(
                            modifier = Modifier.clickable { onItemClick(item) }
                        ) {
                            itemContent(item)
                        }
                    }
                }
            }
        }

        // Spacing between carousels
        Spacer(modifier = Modifier.height(spacingLarge))
    }
}
