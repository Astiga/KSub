package fm.ksub.playerview

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import fm.ksub.ui.common.resolve

/**
 * Shows the snackbars [PlayerViewModel] asks for.
 *
 * The view model emits a description; the text is resolved here, in composition, where a resource
 * context exists. That keeps `getString` out of the view model, which has no such context and
 * cannot reach one under unit test.
 */
@Composable
fun PlayerSnackbarEffect(
    viewModel: PlayerViewModel,
    snackbarHostState: SnackbarHostState
) {
    val request by viewModel.snackbarRequests.collectAsState()

    // Resolved in composition, so both follow locale changes.
    val message = request?.message?.resolve()
    val actionLabel = request?.actionLabel?.resolve()

    LaunchedEffect(request?.id) {
        val current = request ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = message ?: return@LaunchedEffect,
            actionLabel = actionLabel,
            duration = current.duration,
            withDismissAction = current.withDismissAction
        )
        if (result == SnackbarResult.ActionPerformed) {
            current.onAction?.invoke()
        }
    }
}
