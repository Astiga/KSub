package fm.ksub.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import fm.ksub.ui.utils.WithWindowSizeClass
import fm.ksub.domain.usecases.EntityListState
import fm.ksub.theme.*
import fm.ksub.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun <T, S> EntityListScreen(
    title: String,
    state: EntityListState<T, S>,
    onBackClick: () -> Unit,
    onEntityOpen: (T) -> Unit,
    onRetry: () -> Unit,
    sortAction: (@Composable (S?) -> Unit)? = null,
    entityContent: @Composable (T, Modifier) -> Unit,
    onEntitySelect: ((T) -> Unit)? = null,
    detailPane: (@Composable () -> Unit)? = null,
    isPaneActive: Boolean = false,
    canPaneGoBack: Boolean = false,
    onPaneBack: () -> Unit = {},
    onPaneCollapse: () -> Unit = {},
    selectedEntityId: String? = null,
    entityId: ((T) -> String)? = null,
    gridAdaptiveSize: Dp = 150.dp,
    onLoadMore: (() -> Unit)? = null
) {
    WithWindowSizeClass { windowSizeClass ->
        // Two-pane only on genuinely wide (landscape tablet / desktop) screens. Medium widths
        // (tablet portrait, phone landscape) keep the full-screen push.
        val twoPaneCapable = windowSizeClass == WindowSizeClass.Expanded &&
            onEntitySelect != null && detailPane != null
        val onEntityClick: (T) -> Unit = { entity ->
            if (twoPaneCapable) onEntitySelect!!(entity) else onEntityOpen(entity)
        }
        // Highlight the selected card only while the pane is showing it.
        val highlightId = if (twoPaneCapable && isPaneActive) selectedEntityId else null

        // Hoisted above the layout branch so the list keeps its scroll position when the pane
        // opens/closes (the grid is otherwise recreated in a new position and resets to top).
        val gridState = rememberLazyGridState()

        if (!twoPaneCapable || !isPaneActive) {
            EntityListContent(
                title = title,
                state = state,
                onBackClick = onBackClick,
                onEntityClick = onEntityClick,
                onRetry = onRetry,
                sortAction = sortAction,
                entityContent = entityContent,
                selectedEntityId = highlightId,
                entityId = entityId,
                gridState = gridState,
                gridAdaptiveSize = gridAdaptiveSize,
                onLoadMore = onLoadMore
            )
        } else {
            Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Box(modifier = Modifier.weight(0.6f)) {
                    EntityListContent(
                        title = title,
                        state = state,
                        onBackClick = onBackClick,
                        onEntityClick = onEntityClick,
                        onRetry = onRetry,
                        sortAction = sortAction,
                        entityContent = entityContent,
                        selectedEntityId = highlightId,
                        entityId = entityId,
                        gridState = gridState,
                        gridAdaptiveSize = gridAdaptiveSize,
                        onLoadMore = onLoadMore
                    )
                }

                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline))

                Column(modifier = Modifier.weight(0.4f)) {
                    PaneHeader(
                        canGoBack = canPaneGoBack,
                        onBack = onPaneBack,
                        onCollapse = onPaneCollapse
                    )
                    Box(modifier = Modifier.fillMaxSize()) {
                        detailPane!!()
                    }
                }
            }
        }
    }
}

@Composable
private fun PaneHeader(
    canGoBack: Boolean,
    onBack: () -> Unit,
    onCollapse: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (canGoBack) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.pane_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onCollapse) {
            Icon(
                Icons.Default.Close,
                contentDescription = stringResource(Res.string.pane_collapse),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T, S> EntityListContent(
    title: String,
    state: EntityListState<T, S>,
    onBackClick: () -> Unit,
    onEntityClick: (T) -> Unit,
    onRetry: () -> Unit,
    sortAction: (@Composable (S?) -> Unit)? = null,
    entityContent: @Composable (T, Modifier) -> Unit,
    selectedEntityId: String? = null,
    entityId: ((T) -> String)? = null,
    gridState: LazyGridState,
    gridAdaptiveSize: Dp = 150.dp,
    onLoadMore: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                }
            },
            actions = {
                if (sortAction != null && state is EntityListState.Success) {
                    sortAction(state.sortType)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                actionIconContentColor = MaterialTheme.colorScheme.onBackground
            )
        )
        Box(modifier = Modifier.fillMaxSize()) {
            when (state) {
                is EntityListState.Initial, is EntityListState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                is EntityListState.Error -> {
                    ErrorView(message = state.message, onRetry = onRetry)
                }
                is EntityListState.Success -> {
                    EntityGrid(
                        entities = state.entities,
                        onEntityClick = onEntityClick,
                        entityContent = entityContent,
                        selectedEntityId = selectedEntityId,
                        entityId = entityId,
                        gridState = gridState,
                        gridAdaptiveSize = gridAdaptiveSize,
                        modifier = Modifier.fillMaxSize(),
                        hasMore = state.hasMore,
                        isLoadingMore = state.isLoadingMore,
                        onLoadMore = onLoadMore
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> EntityGrid(
    entities: List<T>,
    onEntityClick: (T) -> Unit,
    entityContent: @Composable (T, Modifier) -> Unit,
    gridState: LazyGridState,
    selectedEntityId: String? = null,
    entityId: ((T) -> String)? = null,
    gridAdaptiveSize: Dp,
    modifier: Modifier = Modifier,
    hasMore: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: (() -> Unit)? = null
) {
    // Bring the selected card into view (centred) when the selection changes — e.g. selecting an
    // album far down the list should scroll it into the visible pane, not leave it off-screen.
    LaunchedEffect(selectedEntityId, entities) {
        if (selectedEntityId == null || entityId == null) return@LaunchedEffect
        val index = entities.indexOfFirst { entityId(it) == selectedEntityId }
        if (index < 0) return@LaunchedEffect
        val info = gridState.layoutInfo
        val viewportHeight = info.viewportSize.height
        val itemHeight = info.visibleItemsInfo.firstOrNull()?.size?.height ?: 0
        val centreOffset = -(((viewportHeight - itemHeight) / 2).coerceAtLeast(0))
        gridState.animateScrollToItem(index, centreOffset)
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(gridAdaptiveSize),
        contentPadding = PaddingValues(spacingMedium),
        horizontalArrangement = Arrangement.spacedBy(spacingMedium),
        verticalArrangement = Arrangement.spacedBy(spacingMedium),
        modifier = modifier
    ) {
        items(entities) { entity ->
            val isSelected = entityId != null && selectedEntityId != null &&
                entityId(entity) == selectedEntityId
            val itemModifier = Modifier
                .clip(RoundedCornerShape(borderRadiusMedium))
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(borderRadiusMedium)
                        )
                    } else {
                        Modifier
                    }
                )
                .clickable { onEntityClick(entity) }
            entityContent(entity, itemModifier)
        }
        if (onLoadMore != null && hasMore) {
            item(
                span = { GridItemSpan(maxLineSpan) }
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(spacingMedium),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoadingMore) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    } else {
                        LaunchedEffect(Unit) {
                            onLoadMore()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorView(message: UiText?, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message?.resolve() ?: stringResource(Res.string.error_unknown), color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(spacingMedium))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Text(stringResource(Res.string.retry), color = MaterialTheme.colorScheme.onSecondary)
        }
    }
}
