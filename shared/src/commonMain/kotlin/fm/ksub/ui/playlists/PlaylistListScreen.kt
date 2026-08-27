package fm.ksub.ui.playlists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import fm.ksub.ui.common.DetailPaneHost
import fm.ksub.ui.common.EntityListScreen
import fm.ksub.ui.components.PlaylistCard
import fm.ksub.decompose.common.DetailPaneConfig
import fm.ksub.decompose.playlists.PlaylistListComponent
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.playlists_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlaylistListScreen(component: PlaylistListComponent) {
    val state by component.viewModel.state.collectAsState()
    val paneStack by component.detailPane.childStack.subscribeAsState()
    val activeConfig = paneStack.active.configuration
    val isPaneActive = activeConfig != DetailPaneConfig.None
    val canPaneGoBack = isPaneActive && paneStack.backStack.isNotEmpty()
    val selectedPlaylistId = (activeConfig as? DetailPaneConfig.Playlist)?.id

    EntityListScreen(
        title = stringResource(Res.string.playlists_title),
        state = state,
        onBackClick = { component.onBackClick() },
        onEntityOpen = { component.onPlaylistClick(it) },
        onEntitySelect = { component.detailPane.show(DetailPaneConfig.Playlist(it.id)) },
        onRetry = { component.viewModel.refreshPlaylists() },
        entityContent = { playlist, modifier ->
            PlaylistCard(
                playlist = playlist,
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
        selectedEntityId = selectedPlaylistId,
        entityId = { it.id }
    )
}
