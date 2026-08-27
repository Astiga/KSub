package fm.ksub.ui.common

import androidx.compose.material3.SnackbarDuration

/**
 * A snackbar a ViewModel wants shown, described rather than displayed.
 *
 * The text stays a [UiText] so it is resolved in composition, where a resource context exists.
 * [id] makes each request distinct, so re-emitting the same message still triggers a new snackbar.
 */
data class SnackbarRequest(
    val id: Long,
    val message: UiText,
    val actionLabel: UiText? = null,
    val duration: SnackbarDuration = SnackbarDuration.Short,
    val withDismissAction: Boolean = false,
    /** Invoked if the user taps [actionLabel]. */
    val onAction: (() -> Unit)? = null
)
