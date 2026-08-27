package fm.ksub.ui.utils

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import fm.ksub.theme.WindowSizeClass
import fm.ksub.theme.calculateWindowSizeClass

/**
 * Provides the current WindowSizeClass to its content based on available width
 */
@Composable
fun WithWindowSizeClass(
    modifier: Modifier = Modifier,
    content: @Composable (WindowSizeClass) -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        val windowSizeClass = calculateWindowSizeClass(maxWidth)
        content(windowSizeClass)
    }
}
