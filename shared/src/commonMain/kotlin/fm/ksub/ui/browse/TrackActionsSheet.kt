package fm.ksub.ui.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import fm.ksub.domain.models.TrackItem
import fm.ksub.theme.*
import fm.ksub.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * Data class representing an action in the actions sheet.
 */
private data class SheetAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit
)

/**
 * Generic actions sheet that can be reused for different contexts.
 * Uses composition to avoid duplication between track and folder actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionsSheet(
    title: String,
    subtitle: String,
    actions: List<SheetAction>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacingMedium)
        ) {
            // Header
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = spacingMedium)
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = spacingLarge)
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Spacer(modifier = Modifier.height(spacingMedium))

            // Actions
            actions.forEach { action ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            action.onClick()
                            onDismiss()
                        }
                        .padding(vertical = spacingMedium),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(iconSizeMedium)
                    )
                    Spacer(modifier = Modifier.width(spacingMedium))
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacingMedium))
        }
    }
}

@Composable
fun TrackActionsSheet(
    track: TrackItem,
    onPlayNow: () -> Unit,
    onAddToQueue: () -> Unit,
    onDismiss: () -> Unit
) {
    val actions = listOf(
        SheetAction(
            icon = Icons.Default.PlayArrow,
            label = stringResource(Res.string.play_now),
            onClick = onPlayNow
        ),
        SheetAction(
            icon = Icons.Default.Add,
            label = stringResource(Res.string.add_to_queue),
            onClick = onAddToQueue
        )
    )

    ActionsSheet(
        title = track.name,
        subtitle = track.artists.joinToString(", ") { it.name },
        actions = actions,
        onDismiss = onDismiss
    )
}

@Composable
fun FolderActionsSheet(
    folderName: String,
    trackCount: Int?,
    onPlayAllTracks: () -> Unit,
    onAddAllTracks: () -> Unit,
    onDismiss: () -> Unit
) {
    val actions = listOf(
        SheetAction(
            icon = Icons.Default.PlayArrow,
            label = stringResource(Res.string.play_all_tracks_in_folder),
            onClick = onPlayAllTracks
        ),
        SheetAction(
            icon = Icons.Default.Add,
            label = stringResource(Res.string.add_all_tracks_to_queue),
            onClick = onAddAllTracks
        )
    )

    ActionsSheet(
        title = folderName,
        subtitle = if (trackCount != null) {
        "$trackCount ${stringResource(if (trackCount == 1) Res.string.track_singular else Res.string.track_plural)}"
    } else {
        stringResource(Res.string.folder_actions)
    },
        actions = actions,
        onDismiss = onDismiss
    )
}
