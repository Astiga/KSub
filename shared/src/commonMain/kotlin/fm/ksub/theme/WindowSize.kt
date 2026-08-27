package fm.ksub.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Breakpoints following Material Design 3 guidelines
object WindowSizeBreakpoints {
    val Compact = 600.dp  // Phone in portrait
    val Medium = 840.dp   // Tablet or phone in landscape
}

enum class WindowSizeClass {
    Compact,  // < 600dp - Phone portrait
    Medium,   // 600dp - 840dp - Tablet portrait or phone landscape
    Expanded  // >= 840dp - Tablet landscape or desktop
}

/**
 * Determines the window size class based on the smallest dimension
 * @param width Current window width
 * @return WindowSizeClass based on width
 */
fun calculateWindowSizeClass(width: Dp): WindowSizeClass {
    return when {
        width < WindowSizeBreakpoints.Compact -> WindowSizeClass.Compact
        width < WindowSizeBreakpoints.Medium -> WindowSizeClass.Medium
        else -> WindowSizeClass.Expanded
    }
}

/**
 * Helper to determine if screen should use phone layout
 */
fun WindowSizeClass.isCompact(): Boolean = this == WindowSizeClass.Compact

/**
 * Helper to determine if screen should use tablet/desktop layout
 */
fun WindowSizeClass.isExpandedOrMedium(): Boolean =
    this == WindowSizeClass.Medium || this == WindowSizeClass.Expanded
