package fm.ksub.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.nav_home
import fm.ksub.shared.generated.resources.nav_library
import fm.ksub.shared.generated.resources.nav_search
import org.jetbrains.compose.resources.StringResource

/**
 * Represents the top-level navigation destinations in the app
 */
sealed class TopLevelDestination(
    val icon: ImageVector,
    val labelRes: StringResource,
    val enabled: Boolean
) {
    data object Home : TopLevelDestination(
        icon = Icons.Default.Home,
        labelRes = Res.string.nav_home,
        enabled = false
    )

    data object Library : TopLevelDestination(
        icon = Icons.Default.LibraryMusic,
        labelRes = Res.string.nav_library,
        enabled = true
    )

    data object Search : TopLevelDestination(
        icon = Icons.Default.Search,
        labelRes = Res.string.nav_search,
        enabled = false
    )

    companion object {
        fun values(): List<TopLevelDestination> = listOf(Home, Library, Search)
    }
}
