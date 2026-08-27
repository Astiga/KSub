package fm.ksub.ui.navigation

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.coming_soon

/**
 * Navigation rail for tablet/desktop layouts (>= 600dp width)
 * Shows all top-level destinations vertically with icons and labels
 */
@Composable
fun SideNavigationRail(
    selectedDestination: TopLevelDestination,
    onDestinationSelected: (TopLevelDestination) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val comingSoonMessage = stringResource(Res.string.coming_soon)

    NavigationRail(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.width(80.dp)
    ) {
        TopLevelDestination.values().forEach { destination ->
            val isSelected = selectedDestination == destination

            NavigationRailItem(
                selected = isSelected,
                onClick = {
                    if (destination.enabled) {
                        onDestinationSelected(destination)
                    } else {
                        // Show "Coming soon" snackbar for disabled destinations
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = comingSoonMessage,
                                withDismissAction = true
                            )
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = stringResource(destination.labelRes)
                    )
                },
                label = {
                    Text(stringResource(destination.labelRes))
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    unselectedIconColor = MaterialTheme.colorScheme.onBackground.copy(alpha = if (destination.enabled) 0.6f else 0.4f),
                    unselectedTextColor = MaterialTheme.colorScheme.onBackground.copy(alpha = if (destination.enabled) 0.6f else 0.4f)
                )
                // Note: enabled parameter removed so onClick always fires for disabled destinations
            )
        }
    }
}
