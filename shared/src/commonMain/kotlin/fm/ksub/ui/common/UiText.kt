package fm.ksub.ui.common

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Text destined for the UI, resolved as late as possible.
 *
 * Some messages must be localised, others come from an upstream server and cannot be.
 * This keeps both in one state field without pretending server text is translatable.
 */
sealed interface UiText {
    /** Text from an upstream server; passed through verbatim, never localised. */
    data class Raw(val value: String) : UiText

    data class Resource(val id: StringResource, val args: List<Any> = emptyList()) : UiText
}

@Composable
fun UiText.resolve(): String = when (this) {
    is UiText.Raw -> value
    is UiText.Resource -> stringResource(id, *args.toTypedArray())
}
