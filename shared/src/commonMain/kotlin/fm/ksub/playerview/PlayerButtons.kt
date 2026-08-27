package fm.ksub.playerview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import fm.ksub.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Previous track button with tooltip when disabled.
 * Shared between mini player and full player.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviousButton(
    canMovePrevious: Boolean,
    onPrevious: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            if (!canMovePrevious) {
                PlainTooltip {
                    Text(stringResource(Res.string.previous_disabled_start_of_queue))
                }
            }
        },
        state = rememberTooltipState()
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(Res.string.back),
            tint = if (canMovePrevious) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
            modifier = modifier
                .size(size)
                .clickable(enabled = canMovePrevious) { onPrevious() }
        )
    }
}

/**
 * Next track button with tooltip when disabled.
 * Shared between mini player and full player.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextButton(
    canMoveNext: Boolean,
    onNext: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            if (!canMoveNext) {
                PlainTooltip {
                    Text(stringResource(Res.string.next_disabled_end_of_queue))
                }
            }
        },
        state = rememberTooltipState()
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = stringResource(Res.string.forward),
            tint = if (canMoveNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
            modifier = modifier
                .size(size)
                .clickable(enabled = canMoveNext) { onNext() }
        )
    }
}

/**
 * Play/Pause toggle button.
 * Extracted from old PlayerView.kt, shared between mini and full player.
 */
@Composable
fun PlayPauseButton(
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier
) {
    if (isPlaying) {
        Icon(
            painter = painterResource(Res.drawable.baseline_pause_24),
            contentDescription = stringResource(Res.string.pause),
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier
                .size(size)
                .clickable(onClick = onTogglePlayPause)
        )
    } else {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = stringResource(Res.string.play),
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier
                .size(size)
                .clickable(onClick = onTogglePlayPause)
        )
    }
}
