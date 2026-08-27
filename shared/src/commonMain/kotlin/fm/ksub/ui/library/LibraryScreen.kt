package fm.ksub.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fm.ksub.ui.components.AlbumCard
import fm.ksub.ui.components.ArtistCard
import fm.ksub.ui.components.AppTopBar
import fm.ksub.ui.components.ContentRow
import fm.ksub.ui.components.MusicFolderCard
import fm.ksub.ui.components.PlaylistCard
import fm.ksub.decompose.library.LibraryComponent
import fm.ksub.domain.models.AlbumSortType
import fm.ksub.logging.exportLogsWithFeedback
import fm.ksub.theme.spacingLarge
import fm.ksub.theme.spacingMedium
import kotlinx.coroutines.launch
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.carousel_albums_az
import fm.ksub.shared.generated.resources.carousel_artists_az
import fm.ksub.shared.generated.resources.empty_albums
import fm.ksub.shared.generated.resources.empty_artists
import fm.ksub.shared.generated.resources.error_loading_albums
import fm.ksub.ui.common.UiText
import fm.ksub.ui.common.resolve
import fm.ksub.brand.BrandConfig
import fm.ksub.shared.generated.resources.error_loading_artists
import fm.ksub.shared.generated.resources.error_loading_playlists
import fm.ksub.shared.generated.resources.carousel_playlists_az
import fm.ksub.shared.generated.resources.empty_playlists
import fm.ksub.shared.generated.resources.library_title
import fm.ksub.shared.generated.resources.no_logs_to_export
import fm.ksub.shared.generated.resources.preparing_logs
import fm.ksub.shared.generated.resources.retry
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun LibraryScreen(
    component: LibraryComponent,
    modifier: Modifier = Modifier
) {
    val state by component.viewModel.libraryState.collectAsState()
    val snackbarHostState = koinInject<SnackbarHostState>()
    val scope = rememberCoroutineScope()



    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val preparingLogsText = stringResource(Res.string.preparing_logs)
        val noLogsText = stringResource(Res.string.no_logs_to_export)

        AppTopBar(
            title = stringResource(Res.string.library_title),
            showBackButton = false,
            onLogoutClick = { component.onLogout() },
            onExportLogsClick = {
                exportLogsWithFeedback(scope, snackbarHostState, preparingLogsText, noLogsText)
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = spacingLarge)
        ) {
            // Albums A-Z carousel
            AlbumsCarouselSection(
                state = state,
                onSeeAllClick = { component.onSeeAllAlbumsClick(AlbumSortType.NAME_AZ) },
                onAlbumClick = { album -> component.onAlbumClick(album) },
                onRetry = { component.viewModel.retryLoadAlbums() }
            )

            // Artists A-Z carousel
            ArtistsCarouselSection(
                state = state,
                onSeeAllClick = { component.onSeeAllArtistsClick() },
                onArtistClick = { artist -> component.onArtistClick(artist) },
                onRetry = { component.viewModel.retryLoadArtists() }
            )

            // Playlists A-Z carousel
            PlaylistsCarouselSection(
                state = state,
                onSeeAllClick = { component.onSeeAllPlaylistsClick() },
                onPlaylistClick = { playlist -> component.onPlaylistClick(playlist) },
                onRetry = { component.viewModel.retryLoadPlaylists() }
            )

            // Music folders carousel
            MusicFolderCarouselSection(
                state = state,
                onSeeAllClick = { component.onBrowseAllMusicFoldersClick() },
                onMusicFolderClick = { musicFolder -> component.onMusicFolderClick(musicFolder) },
                onRetry = { component.viewModel.retryLoadMusicFolders() }
            )
        }
    }
}

@Composable
private fun <T> CarouselSection(
    isLoading: Boolean,
    error: UiText?,
    title: String,
    errorLabel: String,
    items: List<T>,
    onSeeAllClick: () -> Unit,
    onItemClick: (T) -> Unit,
    onRetry: () -> Unit,
    contentHeight: androidx.compose.ui.unit.Dp = 160.dp,
    emptyStateMessage: String,
    itemContent: @Composable (T) -> Unit
) {
    when {
        isLoading -> {
            CarouselLoadingView(title = title)
        }
        error != null -> {
            CarouselErrorView(
                title = title,
                errorLabel = errorLabel,
                onRetry = onRetry
            )
        }
        else -> {
            ContentRow(
                title = title,
                items = items,
                onSeeAllClick = onSeeAllClick,
                onItemClick = onItemClick,
                contentHeight = contentHeight,
                itemContent = itemContent,
                emptyStateMessage = emptyStateMessage
            )
        }
    }
}

@Composable
private fun AlbumsCarouselSection(
    state: LibraryState,
    onSeeAllClick: () -> Unit,
    onAlbumClick: (fm.ksub.domain.models.Album) -> Unit,
    onRetry: () -> Unit
) {
    CarouselSection(
        isLoading = state.albumsAz.isLoading,
        error = state.albumsAz.error,
        title = stringResource(Res.string.carousel_albums_az),
        errorLabel = stringResource(Res.string.error_loading_albums),
        items = state.albumsAz.items,
        onSeeAllClick = onSeeAllClick,
        onItemClick = onAlbumClick,
        onRetry = onRetry,
        contentHeight = 160.dp,
        emptyStateMessage = stringResource(Res.string.empty_albums),
        itemContent = { album -> AlbumCard(album = album) }
    )
}

@Composable
private fun ArtistsCarouselSection(
    state: LibraryState,
    onSeeAllClick: () -> Unit,
    onArtistClick: (fm.ksub.domain.models.Artist) -> Unit,
    onRetry: () -> Unit
) {
    CarouselSection(
        isLoading = state.artistsAz.isLoading,
        error = state.artistsAz.error,
        title = stringResource(Res.string.carousel_artists_az),
        errorLabel = stringResource(Res.string.error_loading_artists),
        items = state.artistsAz.items,
        onSeeAllClick = onSeeAllClick,
        onItemClick = onArtistClick,
        onRetry = onRetry,
        contentHeight = 160.dp,
        emptyStateMessage = stringResource(Res.string.empty_artists),
        itemContent = { artist -> ArtistCard(artist = artist) }
    )
}

@Composable
private fun PlaylistsCarouselSection(
    state: LibraryState,
    onSeeAllClick: () -> Unit,
    onPlaylistClick: (fm.ksub.domain.models.Playlist) -> Unit,
    onRetry: () -> Unit
) {
    CarouselSection(
        isLoading = state.playlistsAz.isLoading,
        error = state.playlistsAz.error,
        title = stringResource(Res.string.carousel_playlists_az),
        errorLabel = stringResource(Res.string.error_loading_playlists),
        items = state.playlistsAz.items,
        onSeeAllClick = onSeeAllClick,
        onItemClick = onPlaylistClick,
        onRetry = onRetry,
        contentHeight = 160.dp,
        emptyStateMessage = stringResource(Res.string.empty_playlists),
        itemContent = { playlist -> PlaylistCard(playlist = playlist) }
    )
}

@Composable
private fun MusicFolderCarouselSection(
    state: LibraryState,
    onSeeAllClick: () -> Unit,
    onMusicFolderClick: (fm.ksub.network.models.subsonic.MusicFolder) -> Unit,
    onRetry: () -> Unit
) {
    val brandStrings = koinInject<BrandConfig>().strings
    CarouselSection(
        isLoading = state.musicFolders.isLoading,
        error = state.musicFolders.error,
        title = stringResource(brandStrings.musicFolderCarouselTitle),
        errorLabel = state.musicFolders.error?.resolve() ?: "",
        items = state.musicFolders.items,
        onSeeAllClick = onSeeAllClick,
        onItemClick = onMusicFolderClick,
        onRetry = onRetry,
        emptyStateMessage = stringResource(brandStrings.musicFolderEmpty),
        itemContent = { musicFolder -> MusicFolderCard(musicFolder = musicFolder) }
    )
}

@Composable
private fun CarouselLoadingView(title: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(spacingMedium)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacingLarge),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CarouselErrorView(
    title: String,
    errorLabel: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(spacingMedium)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacingMedium),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = errorLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
                TextButton(onClick = onRetry) {
                    Text(
                        text = stringResource(Res.string.retry),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
