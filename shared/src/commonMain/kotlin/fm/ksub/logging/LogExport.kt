package fm.ksub.logging

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Optimistic feedback for the fire-and-forget share. Caller passes already-resolved
 * strings (stringResource is @Composable and can't be read here). Returns nothing —
 * the share sheet/chooser is the terminal UI.
 *
 * @param filePathsProvider override for testing; defaults to [allLogFilePaths].
 * @param shareAction override for testing; defaults to [shareLogFiles].
 */
fun exportLogsWithFeedback(
    scope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    preparingMessage: String,
    noLogsMessage: String,
    filePathsProvider: () -> List<String> = { allLogFilePaths() },
    shareAction: (List<String>) -> Unit = { shareLogFiles(it) },
) {
    val paths = filePathsProvider()
    if (paths.isEmpty()) {
        scope.launch { snackbarHostState.showSnackbar(noLogsMessage) }
        return
    }
    scope.launch { snackbarHostState.showSnackbar(preparingMessage) }
    shareAction(paths)
}
