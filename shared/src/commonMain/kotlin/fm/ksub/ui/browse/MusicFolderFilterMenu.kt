package fm.ksub.ui.browse

import androidx.compose.material3.MaterialTheme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import fm.ksub.brand.BrandConfig
import fm.ksub.network.models.subsonic.MusicFolder
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun MusicFolderFilterMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    musicFolders: List<MusicFolder>,
    selectedMusicFolderId: Int?,
    onMusicFolderSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val brandStrings = koinInject<BrandConfig>().strings
    val allMusicFoldersLabel = stringResource(brandStrings.musicFolderAll)
    val sortedMusicFolders = musicFolders.sortedBy { it.name?.lowercase() }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        // "All music folders" option
        DropdownMenuItem(
            text = { Text(allMusicFoldersLabel, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            onClick = {
                onMusicFolderSelected(null)
                onDismissRequest()
            },
            trailingIcon = if (selectedMusicFolderId == null) {
                {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(brandStrings.musicFolderSelected),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else null
        )

        HorizontalDivider()

        // Individual music folder options (alphabetically sorted)
        sortedMusicFolders.forEach { musicFolder ->
            musicFolder.id?.let { id ->
                DropdownMenuItem(
                    text = { Text(musicFolder.name.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    onClick = {
                        onMusicFolderSelected(id)
                        onDismissRequest()
                    },
                    trailingIcon = if (selectedMusicFolderId == id) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(brandStrings.musicFolderSelected),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null
                )
            }
        }
    }
}