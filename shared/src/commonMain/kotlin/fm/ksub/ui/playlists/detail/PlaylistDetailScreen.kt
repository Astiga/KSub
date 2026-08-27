package fm.ksub.ui.playlists.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.QueueMusic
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
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.theme.*
import fm.ksub.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(component: PlaylistDetailComponent, embedded: Boolean = false) {
    val state by component.viewModel.state.collectAsState()

    if (embedded) {
        PlaylistDetailBody(component = component, state = state)
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text(stringResource(Res.string.playlist_detail_title)) },
            navigationIcon = {
                IconButton(onClick = { component.onOutput(PlaylistDetailComponent.Output.NavigateBack) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground
            )
        )
        PlaylistDetailBody(component = component, state = state)
    }
}

@Composable
private fun PlaylistDetailBody(component: PlaylistDetailComponent, state: PlaylistDetailState) {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (val currentState = state) {
            is PlaylistDetailState.Initial, is PlaylistDetailState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            is PlaylistDetailState.Error -> {
                DetailErrorView(
                    message = currentState.message,
                    onRetry = { component.viewModel.retry() }
                )
            }
            is PlaylistDetailState.Success -> {
                PlaylistDetailContent(
                    state = currentState,
                    onPlayAll = { component.viewModel.playAll() },
                    onAddToQueue = { component.viewModel.addToQueue() },
                    onTrackClick = { component.viewModel.playTrack(it) },
                    onArtistClick = { artistId ->
                        component.onOutput(PlaylistDetailComponent.Output.OnArtistSelected(artistId))
                    }
                )
            }
        }
    }
}

@Composable
private fun PlaylistDetailContent(
    state: PlaylistDetailState.Success,
    onPlayAll: () -> Unit,
    onAddToQueue: () -> Unit,
    onTrackClick: (fm.ksub.domain.models.Track) -> Unit,
    onArtistClick: (String) -> Unit
) {
    val playlist = state.playlist

    val hours = playlist.duration / 3600
    val minutes = (playlist.duration % 3600) / 60
    val durationText = if (hours > 0) {
        "${hours}h ${minutes}m"
    } else {
        "${minutes}m"
    }
    val metadataText = "${playlist.songCount} ${stringResource(Res.string.tracks)} • $durationText"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacingMedium)
    ) {
        item {
            DetailHeader(
                coverArtUrl = playlist.coverArtUrl,
                title = playlist.name,
                metadataText = metadataText,
                placeholderIcon = Icons.Default.QueueMusic,
                playAllLabel = stringResource(Res.string.album_play_all),
                addToQueueLabel = stringResource(Res.string.album_add_to_queue),
                onPlayAll = onPlayAll,
                onAddToQueue = onAddToQueue
            )
        }

        itemsIndexed(playlist.tracks) { index, track ->
            TrackListItem(
                track = track,
                index = (index + 1).toString(),
                isCurrentlyPlaying = track.id == state.currentlyPlayingTrackId,
                showArtist = true,
                onArtistClick = onArtistClick,
                onClick = { onTrackClick(track) }
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
