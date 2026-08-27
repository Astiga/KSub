package fm.ksub.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fm.ksub.ui.utils.WithWindowSizeClass
import fm.ksub.theme.WindowSizeClass
import fm.ksub.theme.isCompact

/**
 * Adaptive navigation scaffold that shows NavigationBar (phone) or NavigationRail (tablet/desktop)
 * based on window size.
 *
 * @param selectedDestination Currently selected top-level destination
 * @param onDestinationSelected Callback when user selects a destination
 * @param snackbarHostState SnackbarHostState for showing "Coming soon" messages
 * @param playerPeekHeight Height of the collapsed player bottom sheet (0.dp if no player)
 * @param showBottomNav Whether to show bottom navigation on compact devices (if false, rendered externally)
 * @param content The main content to display, receives the selectedDestination
 */
@Composable
fun NavigationScaffold(
    selectedDestination: TopLevelDestination,
    onDestinationSelected: (TopLevelDestination) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    
    showBottomNav: Boolean = true,
    content: @Composable (TopLevelDestination) -> Unit
) {
    WithWindowSizeClass(modifier = modifier) { windowSizeClass ->
        when {
            windowSizeClass.isCompact() -> {
                if (showBottomNav) {
                    // Phone layout: Bottom navigation (old behavior for non-scaffold contexts)
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Content fills remaining space above navigation bar
                        // Add bottom padding for player peek so nav bar stays above collapsed sheet
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                
                        ) {
                            content(selectedDestination)
                        }
                        // Navigation bar at bottom
                        BottomNavigationBar(
                            selectedDestination = selectedDestination,
                            onDestinationSelected = onDestinationSelected,
                            snackbarHostState = snackbarHostState
                        )
                    }
                } else {
                    // Phone layout without bottom nav (rendered externally)
                    // Just render content directly, parent handles layout
                    content(selectedDestination)
                }
            }
            else -> {
                // Tablet/Desktop layout: Navigation rail on left
                // Player peek sits above the bottom of the screen, not related to nav rail position
                Row(modifier = Modifier.fillMaxSize()) {
                    // Navigation rail on left side
                    SideNavigationRail(
                        selectedDestination = selectedDestination,
                        onDestinationSelected = onDestinationSelected,
                        snackbarHostState = snackbarHostState
                    )
                    // Content fills remaining space to the right
                    // Add bottom padding for player peek
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            
                    ) {
                        content(selectedDestination)
                    }
                }
            }
        }
    }
}
