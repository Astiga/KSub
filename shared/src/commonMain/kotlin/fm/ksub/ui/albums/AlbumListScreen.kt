package fm.ksub.ui.albums

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import fm.ksub.ui.common.DetailPaneHost
import fm.ksub.ui.common.EntityListScreen
import fm.ksub.ui.common.GenericSortAction
import fm.ksub.ui.common.SortMenuItem
import fm.ksub.ui.components.AlbumCard
import fm.ksub.decompose.albums.AlbumListComponent
import fm.ksub.decompose.common.DetailPaneConfig
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun AlbumListScreen(component: AlbumListComponent) {
    val state by component.viewModel.state.collectAsState()
    // Derive pane flags from the single observed stack so the UI always recomposes in lock-step
    // with navigation (avoids any stale separate-Value observers).
    val paneStack by component.detailPane.childStack.subscribeAsState()
    val activeConfig = paneStack.active.configuration
    val isPaneActive = activeConfig != DetailPaneConfig.None
    val canPaneGoBack = isPaneActive && paneStack.backStack.isNotEmpty()
    val selectedAlbumId = (activeConfig as? DetailPaneConfig.Album)?.id

    EntityListScreen(
        title = stringResource(Res.string.albums_title),
        state = state,
        onBackClick = { component.onBackClick() },
        onEntityOpen = { component.onAlbumClick(it) },
        onEntitySelect = { component.detailPane.show(DetailPaneConfig.Album(it.id)) },
        onRetry = { component.viewModel.refreshAlbums() },
        sortAction = { currentSort ->
            AlbumSortAction(
                currentSortType = currentSort,
                onSortChange = { component.viewModel.changeSortType(it) }
            )
        },
        entityContent = { album, modifier ->
            AlbumCard(
                album = album,
                width = 150.dp,
                imageSize = 150.dp,
                modifier = modifier
            )
        },
        detailPane = { DetailPaneHost(paneStack) },
        isPaneActive = isPaneActive,
        canPaneGoBack = canPaneGoBack,
        onPaneBack = { component.detailPane.back() },
        onPaneCollapse = { component.detailPane.collapse() },
        selectedEntityId = selectedAlbumId,
        entityId = { it.id },
        onLoadMore = { component.viewModel.loadMoreAlbums() }
    )
}

@Composable
private fun AlbumSortAction(
    currentSortType: AlbumSortType?,
    onSortChange: (AlbumSortType) -> Unit
) {
    if (currentSortType != null) GenericSortAction { onDismiss ->
        SortMenuItem(
            label = stringResource(Res.string.sort_recently_added),
            selected = currentSortType == AlbumSortType.RECENTLY_ADDED,
            onClick = {
                onSortChange(AlbumSortType.RECENTLY_ADDED)
                onDismiss()
            }
        )
        SortMenuItem(
            label = stringResource(Res.string.sort_name_az),
            selected = currentSortType == AlbumSortType.NAME_AZ,
            onClick = {
                onSortChange(AlbumSortType.NAME_AZ)
                onDismiss()
            }
        )
        SortMenuItem(
            label = stringResource(Res.string.sort_recently_played),
            selected = currentSortType == AlbumSortType.RECENTLY_PLAYED,
            onClick = {
                onSortChange(AlbumSortType.RECENTLY_PLAYED)
                onDismiss()
            }
        )
    }
}
