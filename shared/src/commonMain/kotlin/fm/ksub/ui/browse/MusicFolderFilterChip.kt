package fm.ksub.ui.browse

import androidx.compose.material3.MaterialTheme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import fm.ksub.brand.BrandConfig
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun MusicFolderFilterChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filterDescription = stringResource(koinInject<BrandConfig>().strings.musicFolderFilter)
    FilterChip(
        selected = false,
        onClick = onClick,
        label = { Text(label, color = MaterialTheme.colorScheme.onSecondaryContainer) },
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = filterDescription,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            // secondaryContainer/onSecondaryContainer is what these roles exist for; the previous
            // primary.copy(alpha = 0.1f) with an onSurface label had no matched pair in light.
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            iconColor = MaterialTheme.colorScheme.primary
        ),
        modifier = modifier
    )
}