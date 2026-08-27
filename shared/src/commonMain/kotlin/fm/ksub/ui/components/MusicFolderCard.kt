package fm.ksub.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.unknown_music_folder
import fm.ksub.network.models.subsonic.MusicFolder
import fm.ksub.theme.borderRadiusMedium
import fm.ksub.theme.spacingSmall
import org.jetbrains.compose.resources.stringResource

/**
 * Music folder card for carousel or grid display
 */
@Composable
fun MusicFolderCard(
    musicFolder: MusicFolder,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(100.dp)
            .height(100.dp)
            .clip(RoundedCornerShape(borderRadiusMedium))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(spacingSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )

        Spacer(modifier = Modifier.height(spacingSmall))

        Text(
            text = musicFolder.name ?: stringResource(Res.string.unknown_music_folder),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
