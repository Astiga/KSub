package fm.ksub.ui.dashboard


import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import fm.ksub.ui.browse.BrowseScreen
import fm.ksub.ui.components.AppTopBar
import fm.ksub.decompose.MusicRoot
import fm.ksub.decompose.dashboard.DashboardComponent
import fm.ksub.localpersistence.LocalPersistenceComponents
import fm.ksub.logging.exportLogsWithFeedback
import fm.ksub.theme.profileImageSize
import fm.ksub.theme.spacingMedium
import fm.ksub.theme.spacingSmall
import kotlinx.coroutines.launch
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.back
import fm.ksub.shared.generated.resources.browser_title
import fm.ksub.shared.generated.resources.export_logs
import fm.ksub.shared.generated.resources.no_logs_to_export
import fm.ksub.shared.generated.resources.preparing_logs
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dashboard(
    dashboardComponent: DashboardComponent,

    rootComponent: MusicRoot? = null,
    localPersistenceComponents: LocalPersistenceComponents = koinInject()
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = koinInject<SnackbarHostState>()

    // Get the browser state to determine folder navigation
    val browserState = dashboardComponent.viewModel.browserState.collectAsState()

    // Check if we're in a subfolder (for folder navigation)
    val isInSubfolder = when (val state = browserState.value) {
        is BrowserState.Success -> state.navigationStack.isNotEmpty()
        else -> false
    }

    // Get title from navigation stack or use the browser title as default
    val browserTitle = stringResource(Res.string.browser_title)
    val title = when (val state = browserState.value) {
        is BrowserState.Success -> {
            if (state.navigationStack.isNotEmpty()) {
                state.navigationStack.lastOrNull()?.title ?: browserTitle
            } else {
                browserTitle
            }
        }
        else -> browserTitle
    }

    fun handleLogout() {
        scope.launch {
            dashboardComponent.viewModel.logout()
            dashboardComponent.onOutPut(DashboardComponent.Output.OnLogout)
        }
    }

    fun handleBackClick() {
        if (isInSubfolder) {
            // Navigate back within folder hierarchy
            dashboardComponent.viewModel.navigateBack()
        } else {
            // Navigate back to Library (previous screen in stack)
            rootComponent?.navigateBack()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top app bar with back navigation and account menu
        // Browse is NOT a top-level destination, so always show back button
        val preparingLogsText = stringResource(Res.string.preparing_logs)
        val noLogsText = stringResource(Res.string.no_logs_to_export)

        AppTopBar(
            title = title,
            showBackButton = true,
            onBackClick = { handleBackClick() },
            onLogoutClick = { handleLogout() },
            onExportLogsClick = {
                exportLogsWithFeedback(scope, snackbarHostState, preparingLogsText, noLogsText)
            }
        )

        // Browser content
        BrowseScreen(dashboardComponent)
    }

}