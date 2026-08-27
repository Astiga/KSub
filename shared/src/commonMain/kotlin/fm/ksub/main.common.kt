package fm.ksub

import androidx.compose.foundation.border
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.coming_soon
import fm.ksub.ui.dashboard.Dashboard
import fm.ksub.ui.library.LibraryScreen
import fm.ksub.ui.login.LoginScreen
import fm.ksub.ui.navigation.BottomNavigationBar
import fm.ksub.ui.navigation.NavigationScaffold
import fm.ksub.ui.navigation.TopLevelDestination
import fm.ksub.ui.splash.SplashScreen
import fm.ksub.brand.BrandConfig
import fm.ksub.decompose.MusicRoot
import fm.ksub.decompose.dashboard.DashboardComponent
import fm.ksub.decompose.albums.AlbumListComponent
import fm.ksub.decompose.albums.detail.AlbumDetailComponent
import fm.ksub.decompose.library.LibraryComponent
import fm.ksub.decompose.playlists.PlaylistListComponent
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.playerview.PlayerSheetContent
import fm.ksub.playerview.PlayerSnackbarEffect
import fm.ksub.theme.playerPeekHeight
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainCommon(
    rootComponent: MusicRoot, isLargeScreen: Boolean
) {
    val dialogOverlay by rootComponent.dialogOverlay.subscribeAsState()
    val scaffoldState = rememberBottomSheetScaffoldState()
    val snackbarHostState = koinInject<SnackbarHostState>()
    val brandConfig = koinInject<BrandConfig>()
    val scope = rememberCoroutineScope()
    val childStack by rootComponent.childStack.subscribeAsState()

    // Resolved in composition so it follows locale changes; the snackbar is shown from a coroutine.
    val comingSoonMessage = stringResource(Res.string.coming_soon)

    // Check if player component exists (show player UI even if queue is empty)
    val hasPlayerContent = dialogOverlay.child?.instance != null

    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // Animate padding based on whether we are heading towards Expanded state
    val isExpanded = scaffoldState.bottomSheetState.targetValue == SheetValue.Expanded
    val animatedTopPadding by animateDpAsState(
        targetValue = if (isExpanded) statusBarHeight else 0.dp,
        label = "sheetSafePadding"
    )

    val protectedDragHandle = @Composable {
        if (hasPlayerContent) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(animatedTopPadding))
                BottomSheetDefaults.DragHandle()
            }
        }
    }

    // Check if current screen should show bottom navigation (Library or Browse on compact devices)
    val currentChild = childStack.active.instance
    val shouldShowBottomNav = currentChild is MusicRoot.Child.Library ||
                              currentChild is MusicRoot.Child.Dashboard ||
                              currentChild is MusicRoot.Child.AlbumList ||
                              currentChild is MusicRoot.Child.AlbumDetail ||
                              currentChild is MusicRoot.Child.ArtistList || currentChild is MusicRoot.Child.ArtistDetail ||
                              currentChild is MusicRoot.Child.PlaylistList ||
                              currentChild is MusicRoot.Child.PlaylistDetail

    MusicAppTheme(brandConfig = brandConfig) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompact = maxWidth < 600.dp

            // Both layout branches paint the player sheet `surface`, deliberately: it is a themed
            // M3 surface — near-white in Baseline light with matched onSurface content — not a
            // scrim over what is behind it.
            if (isCompact && shouldShowBottomNav) {
                // Compact layout with bottom navigation
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        BottomNavigationBar(
                            selectedDestination = TopLevelDestination.Library,
                            onDestinationSelected = { destination ->
                                when (destination) {
                                    TopLevelDestination.Library -> {
                                        if (currentChild is MusicRoot.Child.Dashboard) {
                                            rootComponent.navigateBack()
                                        }
                                    }
                                    else -> {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(comingSoonMessage)
                                        }
                                    }
                                }
                            },
                            snackbarHostState = snackbarHostState
                        )
                    },
                    content = { paddingValues ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues)
                        ) {
                            BottomSheetScaffold(
                                scaffoldState = scaffoldState,
                                sheetContent = {
                                    dialogOverlay.child?.instance?.also { playerComponent ->
                                        PlayerSheetContent(playerComponent = playerComponent)
                                    } ?: Box(modifier = Modifier.height(1.dp))
                                },
                                sheetDragHandle = protectedDragHandle,
                                // See the note above the layout split.
                                sheetContainerColor = MaterialTheme.colorScheme.surface,
                                sheetPeekHeight = if (hasPlayerContent) playerPeekHeight else 0.dp,
                                modifier = Modifier.weight(1f)
                            ) { innerPadding ->
                                Box(modifier = Modifier.padding(innerPadding)) {
                                    MainContent(rootComponent, isLargeScreen, isCompact)
                                }
                            }
                        }
                    }
                )
            } else {
                // Expanded layout or no bottom nav
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomSheetScaffold(
                        scaffoldState = scaffoldState,
                        sheetContent = {
                            dialogOverlay.child?.instance?.also { playerComponent ->
                                PlayerSheetContent(playerComponent = playerComponent)
                        } ?: Box(modifier = Modifier.height(1.dp))
                        },
                        sheetDragHandle = protectedDragHandle,
                        // See the note above the layout split.
                        sheetContainerColor = MaterialTheme.colorScheme.surface,
                        sheetPeekHeight = if (hasPlayerContent) playerPeekHeight else 0.dp,
                        modifier = Modifier.fillMaxSize()
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            MainContent(rootComponent, isLargeScreen, isCompact)
                        }
                    }
                }
            }

            // Global SnackbarHost - always on top
            val snackbarPadding = if (hasPlayerContent) playerPeekHeight + 16.dp else 16.dp
            val totalBottomPadding = if (isCompact && shouldShowBottomNav) {
                snackbarPadding + 80.dp // Add nav bar height
            } else {
                snackbarPadding
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = totalBottomPadding),
                contentAlignment = Alignment.BottomCenter
            ) {
                SnackbarHost(hostState = snackbarHostState)
            }

            // Drives the player's snackbars. Lives here, alongside the host, so queue messages
            // still appear when the player sheet itself is collapsed.
            dialogOverlay.child?.instance?.let { playerComponent ->
                PlayerSnackbarEffect(
                    viewModel = playerComponent.viewModel,
                    snackbarHostState = snackbarHostState
                )
            }
        }
    }
}

@Composable
private fun MainContent(
    rootComponent: MusicRoot,
    isLargeScreen: Boolean,
    isCompact: Boolean
) {
    Children(stack = rootComponent.childStack) {
        when (val child = it.instance) {
            is MusicRoot.Child.Splash -> SplashScreen(child.splashComponent)
            is MusicRoot.Child.Login -> LoginScreen(child.loginComponent)
            is MusicRoot.Child.Dashboard -> BrowseWithNavigation(
                browseComponent = child.detailsComponent,
                rootComponent = rootComponent,
                showBottomNav = !isCompact
            )
            is MusicRoot.Child.Library -> LibraryWithNavigation(
                libraryComponent = child.libraryComponent,
                rootComponent = rootComponent,
                showBottomNav = !isCompact
            )
            is MusicRoot.Child.ArtistList -> ArtistListWithNavigation(
                component = child.component,
                rootComponent = rootComponent,
                showBottomNav = !isCompact
            )
            is MusicRoot.Child.AlbumList -> AlbumListWithNavigation(
                component = child.component,
                rootComponent = rootComponent,
                showBottomNav = !isCompact
            )
            is MusicRoot.Child.AlbumDetail -> AlbumDetailWithNavigation(
                component = child.component,
                rootComponent = rootComponent,
                showBottomNav = !isCompact
            )
            is MusicRoot.Child.ArtistDetail -> ArtistDetailWithNavigation(
                component = child.component,
                rootComponent = rootComponent,
                showBottomNav = !isCompact
            )
            is MusicRoot.Child.PlaylistList -> PlaylistListWithNavigation(
                component = child.component,
                rootComponent = rootComponent,
                showBottomNav = !isCompact
            )
            is MusicRoot.Child.PlaylistDetail -> PlaylistDetailWithNavigation(
                component = child.component,
                rootComponent = rootComponent,
                showBottomNav = !isCompact
            )
        }
        }
    }

@Composable
private fun BrowseWithNavigation(
    browseComponent: DashboardComponent,
    rootComponent: MusicRoot,
    showBottomNav: Boolean
) {
    val snackbarHostState = koinInject<SnackbarHostState>()
    NavigationScaffold(
        selectedDestination = TopLevelDestination.Library,
        onDestinationSelected = { destination ->
            if (destination == TopLevelDestination.Library) rootComponent.navigateBack()
        },
        snackbarHostState = snackbarHostState,
        showBottomNav = showBottomNav
    ) {
        Dashboard(
            dashboardComponent = browseComponent,
            rootComponent = rootComponent
        )
    }
}

@Composable
private fun AlbumListWithNavigation(
    component: AlbumListComponent,
    rootComponent: MusicRoot,
    showBottomNav: Boolean
) {
    val snackbarHostState = koinInject<SnackbarHostState>()
    NavigationScaffold(
        selectedDestination = TopLevelDestination.Library,
        onDestinationSelected = { destination ->
            if (destination == TopLevelDestination.Library) rootComponent.navigateBack()
        },
        snackbarHostState = snackbarHostState,
        showBottomNav = showBottomNav
    ) {
        fm.ksub.ui.albums.AlbumListScreen(component = component)
    }
}

@Composable
private fun AlbumDetailWithNavigation(
    component: AlbumDetailComponent,
    rootComponent: MusicRoot,
    showBottomNav: Boolean
) {
    val snackbarHostState = koinInject<SnackbarHostState>()
    NavigationScaffold(
        selectedDestination = TopLevelDestination.Library,
        onDestinationSelected = { destination ->
            if (destination == TopLevelDestination.Library) rootComponent.navigateBack()
        },
        snackbarHostState = snackbarHostState,
        showBottomNav = showBottomNav
    ) {
        fm.ksub.ui.albums.detail.AlbumDetailScreen(component = component)
    }
}

@Composable
private fun LibraryWithNavigation(
    libraryComponent: LibraryComponent,
    rootComponent: MusicRoot,
    showBottomNav: Boolean
) {
    val snackbarHostState = koinInject<SnackbarHostState>()
    var selectedDestination by remember { mutableStateOf<TopLevelDestination>(TopLevelDestination.Library) }
    NavigationScaffold(
        selectedDestination = selectedDestination,
        onDestinationSelected = { },
        snackbarHostState = snackbarHostState,
        showBottomNav = showBottomNav
    ) { destination ->
        if (destination == TopLevelDestination.Library) {
            LibraryScreen(component = libraryComponent, modifier = Modifier.fillMaxSize())
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.coming_soon), color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }
}


@Composable
private fun ArtistListWithNavigation(
    component: fm.ksub.decompose.artists.ArtistListComponent,
    rootComponent: MusicRoot,
    showBottomNav: Boolean
) {
    val snackbarHostState = koinInject<SnackbarHostState>()
    NavigationScaffold(
        selectedDestination = TopLevelDestination.Library,
        onDestinationSelected = { destination ->
            if (destination == TopLevelDestination.Library) rootComponent.navigateBack()
        },
        snackbarHostState = snackbarHostState,
        showBottomNav = showBottomNav
    ) {
        fm.ksub.ui.artists.ArtistListScreen(component = component)
    }
}

@Composable
private fun ArtistDetailWithNavigation(
    component: fm.ksub.decompose.artists.detail.ArtistDetailComponent,
    rootComponent: MusicRoot,
    showBottomNav: Boolean
) {
    val snackbarHostState = koinInject<SnackbarHostState>()
    NavigationScaffold(
        selectedDestination = TopLevelDestination.Library,
        onDestinationSelected = { destination ->
            if (destination == TopLevelDestination.Library) rootComponent.navigateBack()
        },
        snackbarHostState = snackbarHostState,
        showBottomNav = showBottomNav
    ) {
        fm.ksub.ui.artists.detail.ArtistDetailScreen(component = component)
    }
}

@Composable
private fun PlaylistDetailWithNavigation(
    component: PlaylistDetailComponent,
    rootComponent: MusicRoot,
    showBottomNav: Boolean
) {
    val snackbarHostState = koinInject<SnackbarHostState>()
    NavigationScaffold(
        selectedDestination = TopLevelDestination.Library,
        onDestinationSelected = { destination ->
            if (destination == TopLevelDestination.Library) rootComponent.navigateBack()
        },
        snackbarHostState = snackbarHostState,
        showBottomNav = showBottomNav
    ) {
        fm.ksub.ui.playlists.detail.PlaylistDetailScreen(component = component)
    }
}

@Composable
private fun PlaylistListWithNavigation(
    component: PlaylistListComponent,
    rootComponent: MusicRoot,
    showBottomNav: Boolean
) {
    val snackbarHostState = koinInject<SnackbarHostState>()
    NavigationScaffold(
        selectedDestination = TopLevelDestination.Library,
        onDestinationSelected = { destination ->
            if (destination == TopLevelDestination.Library) rootComponent.navigateBack()
        },
        snackbarHostState = snackbarHostState,
        showBottomNav = showBottomNav
    ) {
        fm.ksub.ui.playlists.PlaylistListScreen(component = component)
    }
}
