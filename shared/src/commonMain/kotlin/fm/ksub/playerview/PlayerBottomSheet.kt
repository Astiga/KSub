package fm.ksub.playerview

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.seiko.imageloader.rememberImagePainter
import fm.ksub.ui.playqueue.QueueItemView
import fm.ksub.brand.BrandConfig
import fm.ksub.brand.coverArtPlaceholderForScheme
import fm.ksub.decompose.player.PlayerComponent
import fm.ksub.domain.models.TrackItem
import fm.ksub.theme.*
import fm.ksub.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun PlayerSheetContent(
    playerComponent: PlayerComponent
) {
    val state = playerComponent.viewModel.playerViewState.collectAsState()
    val queueState = playerComponent.viewModel.queueState.collectAsState()
    val trackList = queueState.value.tracks
    val currentIndex = queueState.value.currentIndex
    val isPlaying = state.value.isPlaying
    val isBuffering = state.value.isBuffering
    val currentPosition = state.value.currentPosition
    val duration = state.value.duration

    // Sheet content - BottomSheetScaffold handles expand/collapse via drag
    // Deliberately `surface`, not a scrim over the content behind: the player sheet is a normal
    // themed M3 surface, and its album artwork is content on that surface, not the ground. In
    // Baseline light the sheet is near-white with onSurface text/controls — correct M3 behaviour,
    // not a defect. The only fixed-dark elements are the ones that sit *on* the artwork: the
    // progress track below and the buffering overlay.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Show empty state if no tracks, otherwise show player
        if (trackList.isEmpty()) {
            EmptyMiniPlayerContent()
            // Still show queue list with header even when empty
            QueueListContent(
                trackList = trackList,
                currentIndex = currentIndex,
                onRemoveTrack = { index -> playerComponent.viewModel.removeTrack(index) },
                onPlayTrack = { index ->
                    playerComponent.viewModel.setBuffering(true)
                    playerComponent.viewModel.playTrackAtIndex(index)
                },
                onClearQueue = { playerComponent.viewModel.clearQueue() },
                onReorderTrack = { fromIndex, toIndex ->
                    playerComponent.viewModel.reorderTrack(fromIndex, toIndex)
                }
            )
            return@Column
        }

        val currentTrack = trackList.getOrNull(currentIndex)
        if (currentTrack == null) {
            return@Column
        }

        // Mini player (always visible - has all controls)
        MiniPlayerContent(
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            currentPosition = currentPosition,
            duration = duration,
            canMovePrevious = playerComponent.viewModel.canMovePrevious(),
            canMoveNext = playerComponent.viewModel.canMoveNext(),
            onTogglePlayPause = { playerComponent.viewModel.togglePlayPause() },
            onPrevious = {
                playerComponent.viewModel.setBuffering(true)
                playerComponent.viewModel.playPreviousTrack()
            },
            onNext = {
                playerComponent.viewModel.setBuffering(true)
                playerComponent.viewModel.playNextTrack()
            },
            onRewind = { playerComponent.viewModel.rewind5Seconds() },
            onForward = { playerComponent.viewModel.forward5Seconds() }
        )

        // Queue list (only visible when expanded via drag)
        QueueListContent(
            trackList = trackList,
            currentIndex = currentIndex,
            onRemoveTrack = { index -> playerComponent.viewModel.removeTrack(index) },
            onPlayTrack = { index ->
                playerComponent.viewModel.setBuffering(true)
                playerComponent.viewModel.playTrackAtIndex(index)
            },
            onClearQueue = { playerComponent.viewModel.clearQueue() },
            onReorderTrack = { fromIndex, toIndex ->
                playerComponent.viewModel.reorderTrack(fromIndex, toIndex)
            }
        )
    }
}

@Composable
private fun MiniPlayerContent(
    currentTrack: TrackItem,
    isPlaying: Boolean,
    isBuffering: Boolean,
    currentPosition: Long,
    duration: Long?,
    canMovePrevious: Boolean,
    canMoveNext: Boolean,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRewind: () -> Unit,
    onForward: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(spacingMedium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Album artwork with buffering indicator and progress bar
        val coverArtPlaceholder = koinInject<BrandConfig>().coverArtPlaceholderForScheme()
        val painter = rememberImagePainter(
            url = currentTrack.albumImageUrl,
            placeholderPainter = { painterResource(coverArtPlaceholder) },
            errorPainter = { painterResource(coverArtPlaceholder) }
        )

        val progress = if ((duration ?: 0) > 0) {
            currentPosition.toFloat() / (duration?.toFloat() ?: 1f)
        } else {
            0f
        }

        Box(modifier = Modifier.size(49.dp).clip(RoundedCornerShape(borderRadiusSmall))) {
            Image(
                painter = painter,
                contentDescription = currentTrack.albumImageUrl,
                modifier = Modifier
                    .size(49.dp)
                    .clip(RoundedCornerShape(borderRadiusSmall)),
                contentScale = ContentScale.Crop
            )

            // Progress indicator drawn on a Canvas so the bar's ends follow the
            // artwork's rounded corners (M3 LinearProgressIndicator's round caps /
            // track gap left a notch at the bottom corners).
            // Only show when playing and NOT buffering.
            if (isPlaying && !isBuffering) {
                // Fixed black scrim, not a theme colour: this sits on album artwork, not on a
                // themed surface, so it must stay legible whatever the scheme resolves to — both
                // Baseline variants, which the app can now actually show.
                val trackColor = Color.Black.copy(alpha = 0.25f)
                val progressColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                val clampedProgress = progress.coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(
                            RoundedCornerShape(
                                bottomStart = borderRadiusSmall,
                                bottomEnd = borderRadiusSmall
                            )
                        )
                ) {
                    // Full-width translucent track
                    drawRect(color = trackColor)
                    // Accent fill from the left edge up to the current progress
                    drawRect(
                        color = progressColor,
                        size = Size(width = size.width * clampedProgress, height = size.height)
                    )
                }
            }

            if (isBuffering) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Dim the artwork, don't hide it: Baseline scrim is opaque black in both
                        // modes, so it is used at reduced alpha — never as an opaque paint.
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(spacingSmall),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Track info
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = spacingSmall)
        ) {
            Text(
                text = currentTrack.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )

            Text(
                text = currentTrack.artists.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                maxLines = 1,
                modifier = Modifier.padding(top = spacingTiny)
            )
        }

        // All playback controls
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacingTiny)
        ) {
            PreviousButton(
                canMovePrevious = canMovePrevious,
                onPrevious = onPrevious,
                size = iconSizeSmall
            )

            // Rewind 5 seconds
            Icon(
                imageVector = Icons.Filled.Replay5,
                contentDescription = stringResource(Res.string.rewind_5_sec),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(iconSizeSmall)
                    .clickable { onRewind() }
            )

            PlayPauseButton(
                isPlaying = isPlaying,
                onTogglePlayPause = onTogglePlayPause,
                size = iconSizeSmall
            )

            // Forward 5 seconds
            Icon(
                imageVector = Icons.Filled.Forward5,
                contentDescription = stringResource(Res.string.forward_5_sec),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(iconSizeSmall)
                    .clickable { onForward() }
            )

            NextButton(
                canMoveNext = canMoveNext,
                onNext = onNext,
                size = iconSizeSmall
            )
        }
    }
}

@Composable
private fun EmptyMiniPlayerContent() {
    val coverArtPlaceholder = koinInject<BrandConfig>().coverArtPlaceholderForScheme()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(spacingMedium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Default artwork
        Image(
            painter = painterResource(coverArtPlaceholder),
            contentDescription = stringResource(Res.string.no_track_playing),
            modifier = Modifier
                .size(49.dp)
                .clip(RoundedCornerShape(borderRadiusSmall)),
            contentScale = ContentScale.Crop
        )

        // Empty track info
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = spacingSmall)
        ) {
            Text(
                text = stringResource(Res.string.no_tracks_queued),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                maxLines = 1
            )
        }

        // Disabled controls
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacingTiny)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                modifier = Modifier.size(iconSizeSmall)
            )
            Icon(
                imageVector = Icons.Filled.Replay5,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                modifier = Modifier.size(iconSizeSmall)
            )
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                modifier = Modifier.size(iconSizeSmall)
            )
            Icon(
                imageVector = Icons.Filled.Forward5,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                modifier = Modifier.size(iconSizeSmall)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                modifier = Modifier.size(iconSizeSmall)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueListContent(
    trackList: List<TrackItem>,
    currentIndex: Int,
    onRemoveTrack: (Int) -> Unit,
    onPlayTrack: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onReorderTrack: (fromIndex: Int, toIndex: Int) -> Unit
) {
    // Haptic feedback (KMP-compatible)
    val hapticFeedback = LocalHapticFeedback.current

    // Local track list for instant visual updates
    var localTrackList by remember(trackList) { mutableStateOf(trackList) }

    val lazyListState = rememberLazyListState()
    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        // Update local state instantly
        localTrackList = localTrackList.toMutableList().apply {
            add(to.index, removeAt(from.index))
        }

        // Haptic feedback during reorder (TextHandleMove is suitable for continuous feedback)
        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        // Propagate to domain layer
        onReorderTrack(from.index, to.index)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(vertical = spacingSmall)
    ) {
        // Queue header with clear button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = spacingMedium, bottom = spacingMedium, start = spacingLarge),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.play_queue),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Clear queue button with tooltip
            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = {
                    PlainTooltip {
                        Text(stringResource(Res.string.clear_queue))
                    }
                },
                state = rememberTooltipState()
            ) {
                IconButton(
                    onClick = onClearQueue,
                    enabled = localTrackList.isNotEmpty(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = stringResource(Res.string.clear_queue),
                        tint = if (localTrackList.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                }
            }
        }

        // Queue list or empty message
        if (localTrackList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(spacingLarge),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(Res.string.no_tracks_queued),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                itemsIndexed(
                    items = localTrackList,
                    key = { index, track -> "${index}_${track.id}" }
                ) { index, track ->
                    ReorderableItem(reorderableLazyListState, key = "${index}_${track.id}") { isDragging ->
                        // Capture current index to avoid stale closure bug
                        val currentIndexState by rememberUpdatedState(index)

                        // SwipeToDismissBox state
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart && !isDragging) {
                                    onRemoveTrack(currentIndexState)
                                    true
                                } else {
                                    false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            enableDismissFromEndToStart = !isDragging,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.error),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(Res.string.delete_track),
                                        tint = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier
                                            .padding(end = spacingLarge)
                                            .size(iconSizeMedium)
                                    )
                                }
                            },
                            content = {
                                // Elevation animation for drag visual feedback
                                val elevation by animateDpAsState(
                                    targetValue = if (isDragging) 8.dp else 0.dp,
                                    label = "dragElevation"
                                )

                                QueueItemView(
                                    track = track,
                                    isCurrentTrack = index == currentIndex,
                                    onRemove = { onRemoveTrack(currentIndexState) },
                                    onClick = { onPlayTrack(currentIndexState) },
                                    modifier = Modifier
                                        .shadow(elevation)
                                        .background(
                                            if (isDragging) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                            else Color.Transparent
                                        )
                                        .longPressDraggableHandle(
                                            onDragStarted = {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragStopped = {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        )
                                        .animateItem(),
                                    isDragging = isDragging
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
