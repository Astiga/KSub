package fm.ksub.ui.artists.detail

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seiko.imageloader.rememberImagePainter
import fm.ksub.ui.common.TrackListItem
import fm.ksub.ui.common.UiText
import fm.ksub.ui.common.resolve
import fm.ksub.ui.components.AlbumCard
import fm.ksub.ui.components.ContentRow
import fm.ksub.brand.BrandConfig
import fm.ksub.brand.coverArtPlaceholderForScheme
import fm.ksub.decompose.artists.detail.ArtistDetailComponent
import fm.ksub.theme.*
import fm.ksub.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistDetailScreen(component: ArtistDetailComponent, embedded: Boolean = false) {
    val state by component.viewModel.state.collectAsState()

    if (embedded) {
        ArtistDetailBody(component = component, state = state)
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text(stringResource(Res.string.artist_detail_title)) },
            navigationIcon = {
                IconButton(onClick = { component.onOutput(ArtistDetailComponent.Output.NavigateBack) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground
            )
        )
        ArtistDetailBody(component = component, state = state)
    }
}

@Composable
private fun ArtistDetailBody(component: ArtistDetailComponent, state: ArtistDetailState) {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (val currentState = state) {
            is ArtistDetailState.Initial, is ArtistDetailState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            is ArtistDetailState.Error -> {
                ErrorView(message = currentState.message, onRetry = { component.viewModel.retry() })
            }
            is ArtistDetailState.Success -> {
                ArtistDetailContent(
                    state = currentState,
                    onPlayAll = { component.viewModel.playAll() },
                    onAddToQueue = { component.viewModel.addToQueue() },
                    onTrackClick = { component.viewModel.playTrack(it) },
                    onAlbumClick = { component.viewModel.onAlbumClick(it) },
                    onSeeAllClick = { component.viewModel.onSeeAllAlbumsClick() },
                    onLoadMore = { component.viewModel.loadMoreSongs() }
                )
            }
        }
    }
}

@Composable
private fun ArtistDetailContent(
    state: ArtistDetailState.Success,
    onPlayAll: () -> Unit,
    onAddToQueue: () -> Unit,
    onTrackClick: (fm.ksub.domain.models.Track) -> Unit,
    onAlbumClick: (fm.ksub.domain.models.Album) -> Unit,
    onSeeAllClick: () -> Unit,
    onLoadMore: () -> Unit
) {
    val artist = state.artist

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = spacingMedium)
    ) {
        // Artist Header
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(spacingMedium),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Artist Image
                val coverArtUrl = artist.coverArtUrl
                if (!coverArtUrl.isNullOrEmpty()) {
                    val coverArtPlaceholder = koinInject<BrandConfig>().coverArtPlaceholderForScheme()
                    val artistImagePainter = rememberImagePainter(
                        url = coverArtUrl,
                        placeholderPainter = { painterResource(coverArtPlaceholder) },
                        errorPainter = { painterResource(coverArtPlaceholder) }
                    )
                    Image(
                        painter = artistImagePainter,
                        contentDescription = artist.name,
                        modifier = Modifier
                            .size(200.dp)
                            .shadow(4.dp, RoundedCornerShape(borderRadiusMedium))
                            .clip(RoundedCornerShape(borderRadiusMedium)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = artist.name,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(200.dp)
                    )
                }

                Spacer(modifier = Modifier.height(spacingLarge))

                // Artist Name
                Text(
                    text = artist.name,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                artist.albumCount?.let { count ->
                    Text(
                        text = "$count ${if (count == 1) stringResource(Res.string.album_singular) else stringResource(Res.string.albums_title)}",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(spacingLarge))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = onPlayAll,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.height(48.dp).widthIn(min = 140.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.artist_play_all), color = MaterialTheme.colorScheme.onPrimary)
                    }

                    Spacer(modifier = Modifier.width(spacingMedium))

                    Button(
                        onClick = onAddToQueue,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.height(48.dp).widthIn(min = 140.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.artist_add_to_queue), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(spacingLarge))
            }
        }

        // Albums Carousel
        if (artist.albums.isNotEmpty()) {
            item {
                ContentRow(
                    title = stringResource(Res.string.artist_albums),
                    items = artist.albums,
                    onSeeAllClick = { onSeeAllClick() },
                    onItemClick = onAlbumClick,
                    contentHeight = 160.dp,
                    itemContent = { album -> AlbumCard(album = album) }
                )
            }
        }

        // Songs Header
        item {
            Text(
                text = stringResource(Res.string.artist_songs),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = spacingMedium, vertical = spacingSmall)
            )
        }

        // Track List
        items(artist.tracks) { track ->
            Box(modifier = Modifier.padding(horizontal = spacingMedium)) {
                TrackListItem(
                    track = track,
                    index = track.track?.toString() ?: "",
                    isCurrentlyPlaying = track.id == state.currentlyPlayingTrackId,
                    showArtist = false,
                    onClick = { onTrackClick(track) }
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Lazy load trigger
        item {
            val allAlbumsLoaded = artist.albums.all { album -> artist.tracks.any { it.album == album.name } }
            if (!allAlbumsLoaded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacingMedium),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isLoadingMoreSongs) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    }
                    LaunchedEffect(Unit) {
                        onLoadMore()
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorView(message: UiText?, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message?.resolve() ?: stringResource(Res.string.error_unknown), color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(spacingMedium))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
            Text(stringResource(Res.string.retry), color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}
