package fm.ksub.ui.artists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import fm.ksub.ui.common.DetailPaneHost
import fm.ksub.ui.common.EntityListScreen
import fm.ksub.ui.components.ArtistCard
import fm.ksub.decompose.artists.ArtistListComponent
import fm.ksub.decompose.common.DetailPaneConfig
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.artists_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun ArtistListScreen(component: ArtistListComponent) {
    val state by component.viewModel.state.collectAsState()
    val paneStack by component.detailPane.childStack.subscribeAsState()
    val activeConfig = paneStack.active.configuration
    val isPaneActive = activeConfig != DetailPaneConfig.None
    val canPaneGoBack = isPaneActive && paneStack.backStack.isNotEmpty()
    val selectedArtistId = (activeConfig as? DetailPaneConfig.Artist)?.id

    EntityListScreen(
        title = stringResource(Res.string.artists_title),
        state = state,
        onBackClick = { component.onBackClick() },
        onEntityOpen = { component.onArtistClick(it) },
        onEntitySelect = { component.detailPane.show(DetailPaneConfig.Artist(it.id)) },
        onRetry = { component.viewModel.refreshArtists() },
        entityContent = { artist, modifier ->
            ArtistCard(
                artist = artist,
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
        selectedEntityId = selectedArtistId,
        entityId = { it.id },
        onLoadMore = { component.viewModel.loadMoreArtists() }
    )
}
