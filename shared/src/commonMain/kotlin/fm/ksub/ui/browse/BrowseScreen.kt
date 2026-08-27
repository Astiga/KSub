package fm.ksub.ui.browse

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.seiko.imageloader.rememberImagePainter
import fm.ksub.ui.commonComponents.LoadingScreen
import fm.ksub.brand.BrandConfig
import fm.ksub.brand.coverArtPlaceholderForScheme
import fm.ksub.logging.AppLogger
import fm.ksub.network.redactCredentials
import fm.ksub.ui.dashboard.BrowserState
import fm.ksub.ui.dashboard.NavigationItem
import fm.ksub.decompose.dashboard.DashboardComponent
import fm.ksub.network.mappers.toDomain
import fm.ksub.network.models.subsonic.MusicDirectoryChild
import fm.ksub.network.models.subsonic.MusicFolder
import fm.ksub.theme.borderRadiusMedium
import fm.ksub.theme.borderRadiusSmall
import fm.ksub.theme.iconSizeXXSmall
import fm.ksub.theme.spacingMedium
import fm.ksub.theme.spacingSmall
import fm.ksub.theme.spacingTiny
import kotlinx.coroutines.launch
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.connection_error
import fm.ksub.ui.common.UiText
import fm.ksub.ui.common.resolve
import fm.ksub.shared.generated.resources.folder
import fm.ksub.shared.generated.resources.more_options
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject


@Composable
fun BrowseScreen(
    dashboardComponent: DashboardComponent,

) {
    val browserState = dashboardComponent.viewModel.browserState.collectAsState()
    Box(modifier = Modifier.fillMaxSize()) {
        when (val data = browserState.value) {
            BrowserState.Idle -> Unit
            BrowserState.Loading -> LoadingScreen()
            is BrowserState.Success -> {
                BrowserScreenSuccessLayout(
                    childList = data.data,
                    navigationStack = data.navigationStack,
                    availableMusicFolders = data.availableMusicFolders,
                    selectedMusicFolderId = data.selectedMusicFolderId,
                    onMusicFolderFilterChanged = { musicFolderId ->
                        dashboardComponent.viewModel.setSelectedMusicFolder(musicFolderId)
                    },
                    onDirectoryClick = { directory ->
                        dashboardComponent.viewModel.navigateToDirectory(directory)
                    },
                    onBackClick = {
                        dashboardComponent.viewModel.navigateBack()
                    },
                    currentPlayTrackId = data.playingTrackId,
                    onPlayTrack = { id, list ->
                        val trackItems = list.map { musicItem ->
                            musicItem.toDomain()
                        }
                        dashboardComponent.onOutPut(
                            DashboardComponent.Output.OnTrackSelected(id, trackItems)
                        )
                    },
                    dashboardComponent = dashboardComponent
                )
            }

            is BrowserState.Error -> {
                BrowserScreenErrorLayout(data.message)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreenSuccessLayout(
    childList: List<MusicDirectoryChild?>,
    navigationStack: List<NavigationItem> = emptyList(),
    availableMusicFolders: List<MusicFolder> = emptyList(),
    selectedMusicFolderId: Int? = null,
    onMusicFolderFilterChanged: (Int?) -> Unit = {},
    onDirectoryClick: (MusicDirectoryChild) -> Unit = {},
    onBackClick: () -> Unit = {},
    currentPlayTrackId: String,
    onPlayTrack: (String, List<MusicDirectoryChild>) -> Unit = { _, _ -> },
    dashboardComponent: DashboardComponent? = null,
) {

    val brandConfig = koinInject<BrandConfig>()
    val coverArtPlaceholder = brandConfig.coverArtPlaceholderForScheme()
    val selectedTrack = remember { mutableStateOf(currentPlayTrackId) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showTopBarFolderActions by remember { mutableStateOf(false) }

    LaunchedEffect(currentPlayTrackId) {
        selectedTrack.value = currentPlayTrackId
    }

    val isRootFolder = navigationStack.isEmpty()

    // Get current folder info from navigationStack
    val currentFolder = navigationStack.lastOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        // App bar for current folder (only when inside a folder)
        if (!isRootFolder && currentFolder != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(spacingMedium)) {

                        // Cover art or folder icon (53dp - 1/3 larger than 40dp list items)
                        if (!currentFolder.coverArt.isNullOrEmpty()) {
                            val coverImagePainter = rememberImagePainter(
                                url = currentFolder.coverArt,
                                placeholderPainter = { painterResource(coverArtPlaceholder) },
                                errorPainter = { painterResource(coverArtPlaceholder) }
                            )
                            Image(
                                painter = coverImagePainter,
                                contentDescription = currentFolder.title,
                                modifier = Modifier
                                    .size(53.dp)
                                    .clip(RoundedCornerShape(borderRadiusSmall)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = stringResource(Res.string.folder),
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(53.dp)
                            )
                        }

                        // Folder name
                        Text(
                            text = currentFolder.title,
                            style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                            modifier = Modifier
                                .padding(start = spacingMedium)
                                .weight(1f)
                        )

                        // Ellipsis button aligned to the right
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(Res.string.more_options),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .size(iconSizeXXSmall)
                                .clickable { showTopBarFolderActions = true }
                        )
            }

            // Show folder actions sheet for TopAppBar ellipsis
            if (showTopBarFolderActions && currentFolder != null) {
                val tracksInCurrentFolder = childList.filterNotNull().filter { it.isDir != true }

                if (tracksInCurrentFolder.isEmpty()) {
                    // For empty folder, just dismiss
                    LaunchedEffect(Unit) {
                        showTopBarFolderActions = false
                    }
                } else {
                    FolderActionsSheet(
                        folderName = currentFolder.title,
                        trackCount = tracksInCurrentFolder.size,
                        onPlayAllTracks = {
                            val trackItems = tracksInCurrentFolder.map { it.toDomain() }
                            dashboardComponent?.onOutPut(
                                DashboardComponent.Output.OnPlayAllTracksInFolder(trackItems)
                            )
                        },
                        onAddAllTracks = {
                            val trackItems = tracksInCurrentFolder.map { it.toDomain() }
                            dashboardComponent?.onOutPut(
                                DashboardComponent.Output.OnAddAllTracksToQueue(trackItems)
                            )
                        },
                        onDismiss = {
                            showTopBarFolderActions = false
                        }
                    )
                }
            }
        }

        // Toolbar with filter chip (only at root)
        if (isRootFolder && availableMusicFolders.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = spacingSmall, end = spacingSmall, top = spacingSmall, bottom = spacingSmall),
                horizontalArrangement = Arrangement.Start
            ) {
                Box {
                    val allLabel = stringResource(brandConfig.strings.musicFolderAll)
                    val chipLabel = if (selectedMusicFolderId == null) {
                        allLabel
                    } else {
                        availableMusicFolders.find { it.id == selectedMusicFolderId }?.name ?: allLabel
                    }

                    MusicFolderFilterChip(
                        label = chipLabel,
                        onClick = { showFilterMenu = true }
                    )

                    MusicFolderFilterMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false },
                        musicFolders = availableMusicFolders,
                        selectedMusicFolderId = selectedMusicFolderId,
                        onMusicFolderSelected = { musicFolderId ->
                            onMusicFolderFilterChanged(musicFolderId)
                        }
                    )
                }
            }
        }

        // Directory/file list
        val sortedList = remember(childList) {
            fun parsedTrackNumber(it: MusicDirectoryChild) = try { it.track?.toInt() } catch(e:NumberFormatException) { Int.MAX_VALUE }
            childList.filterNotNull().sortedWith(compareBy({ it.isDir != true }, { parsedTrackNumber(it) ?: Int.MAX_VALUE }, { it.title?.lowercase() ?: "" }))
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(spacingSmall),
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacingSmall),
            contentPadding = PaddingValues(
                top = spacingSmall,
                bottom = spacingMedium
            )
        ) {
            itemsIndexed(
                items = sortedList,
                key = { index, item -> "$index-${item.isDir}-${item.id}" }
            ) { _, directory ->
                if (directory.isDir == true) {
                    DirectoryItem(
                        onDirectoryClick = onDirectoryClick,
                        directory = directory,
                        dashboardComponent = dashboardComponent
                    )
                } else {
                    MusicItem(directory, selectedTrack, sortedList, onPlayTrack, dashboardComponent)
                }
            }
        }
        Spacer(modifier = Modifier.height(spacingMedium))
    }
}


@Composable
private fun MusicItem(
    directory: MusicDirectoryChild,
    selectedTrack: MutableState<String>,
    sortedList: List<MusicDirectoryChild>,
    onPlayTrack: (String, List<MusicDirectoryChild>) -> Unit,
    dashboardComponent: DashboardComponent? = null
) {
    val coverArtPlaceholder = koinInject<BrandConfig>().coverArtPlaceholderForScheme()
    var showTrackActions by remember { mutableStateOf(false) }
    val isSelected = directory.id.orEmpty() == selectedTrack.value
    // Matched foreground for the conditional container: the row flips to primaryContainer when
    // selected, so its text must flip with it.
    val rowForeground = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).fillMaxWidth().background(
            if (isSelected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    // Clicking track row = Play Now behavior (single track only)
                    if (directory.id != null && dashboardComponent != null) {
                        val track = directory.toDomain()
                        dashboardComponent.onOutPut(
                            DashboardComponent.Output.OnPlayNow(track)
                        )
                    }
                }
                .padding(spacingMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val albumImageUrl = rememberImagePainter(
                url = directory.coverArt.orEmpty(),
                placeholderPainter = { painterResource(coverArtPlaceholder) },
                errorPainter = { painterResource(coverArtPlaceholder) },
            )
            Image(
                painter = albumImageUrl,
                contentDescription = "${directory.coverArt}",
                modifier = Modifier.clip(RoundedCornerShape(borderRadiusSmall)).width(40.dp).height(40.dp),
                contentScale = ContentScale.Crop
            )
            Column(Modifier.weight(1f).padding(start = spacingSmall)) {
                Text(
                    text = directory.title.orEmpty(), style = MaterialTheme.typography.bodySmall.copy(
                        color = rowForeground
                    )
                )
                Text(
                    text = directory.artist.orEmpty(), style = MaterialTheme.typography.bodySmall.copy(
                        color = rowForeground
                    ), modifier = Modifier.padding(top = spacingSmall)
                )
            }

            // Ellipsis button for track actions
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(Res.string.more_options),
                tint = rowForeground,
                modifier = Modifier
                    .size(iconSizeXXSmall)
                    .clickable { showTrackActions = true }
            )
        }
    }

    // Show track actions sheet
    if (showTrackActions && directory.id != null && dashboardComponent != null) {
        val track = directory.toDomain()
        TrackActionsSheet(
            track = track,
            onPlayNow = {
                dashboardComponent.onOutPut(
                    DashboardComponent.Output.OnPlayNow(track)
                )
            },
            onAddToQueue = {
                dashboardComponent.onOutPut(
                    DashboardComponent.Output.OnAddToQueue(track)
                )
            },
            onDismiss = {
                showTrackActions = false
            }
        )
    }
}

@Composable
private fun DirectoryItem(
    onDirectoryClick: (MusicDirectoryChild) -> Unit,
    directory: MusicDirectoryChild,
    dashboardComponent: DashboardComponent? = null
) {
    val coverArtPlaceholder = koinInject<BrandConfig>().coverArtPlaceholderForScheme()
    val logger = koinInject<AppLogger>()
    var showFolderActions by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(size = borderRadiusMedium))
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = spacingSmall)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacingMedium, vertical = spacingSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Cover art or folder icon - clickable to navigate
            Box(
                modifier = Modifier.clickable { onDirectoryClick(directory) }
            ) {
                if (!directory.coverArt.isNullOrEmpty()) {
                    val coverImagePainter = rememberImagePainter(
                        url = directory.coverArt,
                        placeholderPainter = { painterResource(coverArtPlaceholder) },
                        errorPainter = {
                            // Show folder icon if image fails to load
                            painterResource(coverArtPlaceholder)
                        }
                    )
                    AlbumWithFolderBadge(coverImagePainter, directory)

                } else {
                    // No cover art - show folder icon
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = stringResource(Res.string.folder),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            // Folder title - clickable to navigate
            Text(
                text = directory.title.orEmpty(),
                style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = spacingSmall)
                    .clickable { onDirectoryClick(directory) }
            )

            // Ellipsis button for folder actions
            if (dashboardComponent != null && directory.id != null) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(Res.string.more_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(iconSizeXXSmall)
                        .clickable {
                            showFolderActions = true
                        }
                )
            }
        }
    }

    // Show folder actions sheet
    if (showFolderActions && directory.id != null && dashboardComponent != null) {
        FolderActionsSheet(
            folderName = directory.title.orEmpty(),
            trackCount = null,
            onPlayAllTracks = {
                scope.launch {
                    try {
                        val tracks = dashboardComponent.viewModel.getTracksInDirectory(directory.id)
                        if (tracks.isNotEmpty()) {
                            val trackItems = tracks.map { it.toDomain() }
                            dashboardComponent.onOutPut(
                                DashboardComponent.Output.OnPlayAllTracksInFolder(trackItems)
                            )
                        }
                    } catch (e: Exception) {
                        logger.error(
                            "BrowseScreen",
                            "Failed to fetch tracks for directory ${directory.id}: ${e.message.orEmpty().redactCredentials()}"
                        )
                    }
                }
            },
            onAddAllTracks = {
                scope.launch {
                    try {
                        val tracks = dashboardComponent.viewModel.getTracksInDirectory(directory.id)
                        if (tracks.isNotEmpty()) {
                            val trackItems = tracks.map { it.toDomain() }
                            dashboardComponent.onOutPut(
                                DashboardComponent.Output.OnAddAllTracksToQueue(trackItems)
                            )
                        }
                    } catch (e: Exception) {
                        logger.error(
                            "BrowseScreen",
                            "Failed to fetch tracks for directory ${directory.id}: ${e.message.orEmpty().redactCredentials()}"
                        )
                    }
                }
            },
            onDismiss = {
                showFolderActions = false
            }
        )
    }
}


@Composable
fun AlbumWithFolderBadge(
    coverImagePainter: Painter,
    directory: MusicDirectoryChild
) {
    Box(modifier = Modifier.size(40.dp)) {
        // Album cover (main visual)
        Image(
            painter = coverImagePainter,
            contentDescription = directory.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(borderRadiusSmall))
                //.shadow(4.dp, RoundedCornerShape(12.dp))
        )

        // Folder badge
        Icon(
            imageVector = Icons.Default.Folder,
            contentDescription = directory.title,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(24.dp)
                .offset(x=spacingTiny, y=spacingTiny)
                .background(
                    color = MaterialTheme.colorScheme.background,
                    shape = CircleShape
                )
                .padding(4.dp)
        )
    }
}

@Composable
fun BrowserScreenErrorLayout(error: UiText) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacingMedium)
        ) {
            Text(
                stringResource(Res.string.connection_error),
                style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(spacingMedium))
            Text(
                error.resolve(),
                style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                textAlign = TextAlign.Center
            )
        }
    }
}
