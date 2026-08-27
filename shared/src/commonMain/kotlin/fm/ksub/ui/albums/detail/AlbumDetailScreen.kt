package fm.ksub.ui.albums.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fm.ksub.ui.common.DetailErrorView
import fm.ksub.ui.common.DetailHeader
import fm.ksub.ui.common.TrackListItem
import fm.ksub.decompose.albums.detail.AlbumDetailComponent
import fm.ksub.theme.*
import fm.ksub.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(component: AlbumDetailComponent, embedded: Boolean = false) {
    val state by component.viewModel.state.collectAsState()

    if (embedded) {
        AlbumDetailBody(component = component, state = state)
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text(stringResource(Res.string.album_detail_title)) },
            navigationIcon = {
                IconButton(onClick = { component.onOutput(AlbumDetailComponent.Output.NavigateBack) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground
            )
        )
        AlbumDetailBody(component = component, state = state)
    }
}

@Composable
private fun AlbumDetailBody(component: AlbumDetailComponent, state: AlbumDetailState) {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (val currentState = state) {
            is AlbumDetailState.Initial, is AlbumDetailState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            is AlbumDetailState.Error -> {
                DetailErrorView(message = currentState.message, onRetry = { component.viewModel.retry() })
            }
            is AlbumDetailState.Success -> {
                AlbumDetailContent(
                    state = currentState,
                    onPlayAll = { component.viewModel.playAll() },
                    onAddToQueue = { component.viewModel.addToQueue() },
                    onTrackClick = { component.viewModel.playTrack(it) }
                )
            }
        }
    }
}

@Composable
private fun AlbumDetailContent(
    state: AlbumDetailState.Success,
    onPlayAll: () -> Unit,
    onAddToQueue: () -> Unit,
    onTrackClick: (fm.ksub.domain.models.Track) -> Unit
) {
    val album = state.album

    val metadataParts = mutableListOf<String>()
    album.artist?.let { metadataParts.add(it) }
    album.year?.let { metadataParts.add(it.toString()) }
    metadataParts.add("${album.songCount} ${stringResource(Res.string.tracks)}")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacingMedium)
    ) {
        item {
            DetailHeader(
                coverArtUrl = album.coverArtUrl,
                title = album.name,
                metadataText = metadataParts.joinToString(" • "),
                placeholderIcon = Icons.Default.Album,
                playAllLabel = stringResource(Res.string.album_play_all),
                addToQueueLabel = stringResource(Res.string.album_add_to_queue),
                onPlayAll = onPlayAll,
                onAddToQueue = onAddToQueue
            )
        }

        itemsIndexed(album.tracks) { _, track ->
            TrackListItem(
                track = track,
                index = track.track?.toString() ?: "",
                isCurrentlyPlaying = track.id == state.currentlyPlayingTrackId,
                showArtist = false,
                onClick = { onTrackClick(track) }
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
