package fm.ksub.decompose

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DelicateDecomposeApi
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.slot.SlotNavigation
import com.arkivanov.decompose.router.slot.activate
import com.arkivanov.decompose.router.slot.childSlot
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.push
import com.arkivanov.decompose.router.stack.replaceAll
import com.arkivanov.decompose.value.Value
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import fm.ksub.decompose.dashboard.DashboardComponent
import fm.ksub.decompose.dashboard.DashboardComponent.Output
import fm.ksub.decompose.dashboard.DashboardComponentImpl
import fm.ksub.decompose.albums.AlbumListComponent
import fm.ksub.decompose.albums.AlbumListComponentImpl
import fm.ksub.decompose.artists.ArtistListComponent
import fm.ksub.decompose.artists.ArtistListComponentImpl

import fm.ksub.decompose.albums.detail.AlbumDetailComponent
import fm.ksub.decompose.albums.detail.AlbumDetailComponentImpl
import fm.ksub.decompose.common.DetailPaneComponent
import fm.ksub.decompose.artists.detail.ArtistDetailComponent
import fm.ksub.decompose.artists.detail.ArtistDetailComponentImpl
import fm.ksub.decompose.library.LibraryComponent
import fm.ksub.decompose.library.LibraryComponentImpl
import fm.ksub.decompose.login.LoginComponent
import fm.ksub.decompose.login.LoginComponentImpl
import fm.ksub.decompose.player.PlayerComponent
import fm.ksub.decompose.player.PlayerComponentImpl
import fm.ksub.decompose.playlists.PlaylistListComponent
import fm.ksub.decompose.playlists.PlaylistListComponentImpl
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponentImpl
import fm.ksub.decompose.splash.SplashComponent
import fm.ksub.decompose.splash.SplashComponentImpl
import fm.ksub.domain.models.TrackItem
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.AlbumListUseCase
import fm.ksub.domain.usecases.ArtistListUseCase
import fm.ksub.domain.usecases.AuthenticationUseCase
import fm.ksub.domain.usecases.BrowserNavigationUseCase
import fm.ksub.domain.usecases.PlaylistListUseCase
import fm.ksub.domain.usecases.PlaylistDetailUseCase
import fm.ksub.localpersistence.LocalPersistenceComponents
import fm.ksub.network.login.LoginApi
import fm.ksub.logging.AppLogger
import fm.ksub.player.MediaPlayerController
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

@OptIn(DelicateDecomposeApi::class)
class MusicRootImpl(
    componentContext: ComponentContext,
) : MusicRoot, ComponentContext by componentContext, KoinComponent {
    private val browserNavigationUseCase: BrowserNavigationUseCase by inject()
    private val mediaPlayerController: MediaPlayerController by inject()
    private val playQueueManager: PlayQueueManager by inject()
    private val localPersistenceComponents: LocalPersistenceComponents by inject()
    private val authenticationUseCase: AuthenticationUseCase by inject()
    private val appLogger: AppLogger by inject()

    private val splash: (ComponentContext, (SplashComponent.Output) -> Unit) -> SplashComponent =
        { childContext, output ->
            SplashComponentImpl(
                componentContext = childContext,
                localPersistenceComponents = localPersistenceComponents,
                output = output
            )
        }

    private val login: (ComponentContext, (LoginComponent.Output) -> Unit) -> LoginComponent =
        { childContext, output ->
            LoginComponentImpl(
                componentContext = childContext,
                authenticationUseCase = authenticationUseCase,
                output = output
            )
        }

    private val browseMain: (ComponentContext, (DashboardComponent.Output) -> Unit, dashboardDetailsInput: SharedFlow<DashboardComponent.Input>) -> DashboardComponent =
        { childContext, output, dashboardDetailsInput ->
            DashboardComponentImpl(
                componentContext = childContext,
                browserNavigationUseCase = browserNavigationUseCase,
                output = output,
                input = dashboardDetailsInput,
                localPersistenceComponents = localPersistenceComponents,
                authenticationUseCase = authenticationUseCase
            )
        }

    private val library: (ComponentContext, (LibraryComponent.Output) -> Unit) -> LibraryComponent =
        { childContext, output ->
            LibraryComponentImpl(
                componentContext = childContext,
                browserNavigationUseCase = browserNavigationUseCase,
                albumListUseCase = getKoin().get<AlbumListUseCase>(),
                artistListUseCase = getKoin().get<ArtistListUseCase>(),
                playlistListUseCase = getKoin().get<PlaylistListUseCase>(),
                output = output
            )
        }

    private val artistList: (ComponentContext, (ArtistListComponent.Output) -> Unit) -> ArtistListComponent =
        { childContext, output ->
            ArtistListComponentImpl(
                componentContext = childContext,
                artistListUseCase = getKoin().get<ArtistListUseCase>(),
                output = output
            )
        }

    private val albumList: (ComponentContext, fm.ksub.domain.models.AlbumSortType, String?, (AlbumListComponent.Output) -> Unit) -> AlbumListComponent =
        { childContext, sortType, artistId, output ->
            AlbumListComponentImpl(
                componentContext = childContext,
                albumListUseCase = getKoin().get<AlbumListUseCase>(),
                initialSortType = sortType,
                artistId = artistId,
                output = output
            )
        }

    private val albumDetail: (ComponentContext, albumId: String, (AlbumDetailComponent.Output) -> Unit) -> AlbumDetailComponent =
        { childContext, albumId, output ->
            AlbumDetailComponentImpl(
                componentContext = childContext,
                albumId = albumId,
                output = output
            )
        }

    private val artistDetail: (ComponentContext, artistId: String, (ArtistDetailComponent.Output) -> Unit) -> ArtistDetailComponent =
        { childContext, artistId, output ->
            ArtistDetailComponentImpl(
                componentContext = childContext,
                artistId = artistId,
                output = output
            )
        }

    private val playlistList: (ComponentContext, (PlaylistListComponent.Output) -> Unit) -> PlaylistListComponent =
        { childContext, output ->
            PlaylistListComponentImpl(
                componentContext = childContext,
                playlistListUseCase = getKoin().get<PlaylistListUseCase>(),
                output = output
            )
        }

    private val playlistDetail: (ComponentContext, playlistId: String, (PlaylistDetailComponent.Output) -> Unit) -> PlaylistDetailComponent =
        { childContext, playlistId, output ->
            PlaylistDetailComponentImpl(
                componentContext = childContext,
                playlistId = playlistId,
                output = output
            )
        }

    private var currentPlayingTrack = "-1"
    private val musicPlayerInput = MutableSharedFlow<PlayerComponent.Input>()
    private val dashboardInput = MutableSharedFlow<DashboardComponent.Input>()

    constructor(
        componentContext: ComponentContext,
        api: Any?,
        mediaPlayerController: MediaPlayerController
    ) : this(componentContext = componentContext)

    private val navigation = StackNavigation<Configuration>()
    private val dialogNavigation = SlotNavigation<DialogConfig>()

    private val stack = childStack(
        source = navigation,
        serializer = serializer(),
        initialConfiguration = Configuration.Splash,
        handleBackButton = true,
        childFactory = ::createChild
    )
    private fun createChild(
        configuration: Configuration, componentContext: ComponentContext
    ): MusicRoot.Child = when (configuration) {
        Configuration.Splash -> MusicRoot.Child.Splash(
            splash(componentContext, ::splashOutput)
        )

        Configuration.Login -> MusicRoot.Child.Login(
            login(componentContext, ::loginOutput)
        )

        Configuration.Dashboard -> MusicRoot.Child.Dashboard(
            browseMain(componentContext, ::browseOutput, dashboardInput)
        )

        Configuration.Library -> MusicRoot.Child.Library(
            library(componentContext, ::libraryOutput)
        )

        Configuration.ArtistList -> MusicRoot.Child.ArtistList(
            artistList(componentContext, ::artistListOutput)
        )

        is Configuration.AlbumList -> MusicRoot.Child.AlbumList(
            albumList(componentContext, configuration.sortType, configuration.artistId, ::albumListOutput)
        )

        is Configuration.AlbumDetail -> MusicRoot.Child.AlbumDetail(
            albumDetail(componentContext, configuration.albumId, ::albumDetailOutput)
        )

        is Configuration.ArtistDetail -> MusicRoot.Child.ArtistDetail(
            artistDetail(componentContext, configuration.artistId, ::artistDetailOutput)
        )

        Configuration.PlaylistList -> MusicRoot.Child.PlaylistList(
            playlistList(componentContext, ::playlistListOutput)
        )

        is Configuration.PlaylistDetail -> MusicRoot.Child.PlaylistDetail(
            playlistDetail(componentContext, configuration.playlistId, ::playlistDetailOutput)
        )
    }
    private fun splashOutput(output: SplashComponent.Output) {
        when (output) {
            SplashComponent.Output.NavigateToLogin -> navigation.replaceAll(
                Configuration.Login
            )

            SplashComponent.Output.NavigateToDashboard -> navigation.replaceAll(
                Configuration.Library
            )
        }
    }

    private fun loginOutput(output: LoginComponent.Output) {
        when (output) {
            LoginComponent.Output.OnLoginSuccessful -> navigation.replaceAll(
                Configuration.Library
            )
        }
    }

    private fun browseOutput(output: DashboardComponent.Output) {
        when (output) {
            is DashboardComponent.Output.OnPlayAllSelected -> {
                val firstTrackId = output.playlist.firstOrNull()?.id ?: ""
                dialogNavigation.activate(DialogConfig(output.playlist, firstTrackId))
                CoroutineScope(Dispatchers.Default).launch {
                    musicPlayerInput.emit(PlayerComponent.Input.PlayAllTracks(output.playlist))
                }
            }

            is DashboardComponent.Output.OnTrackSelected -> {
                dialogNavigation.activate(DialogConfig(output.playlist, output.trackId))
                CoroutineScope(Dispatchers.Default).launch {
                    musicPlayerInput.emit(PlayerComponent.Input.PlayTrack(output.trackId, output.playlist))
                }
            }

            is DashboardComponent.Output.OnPlayNow -> {
                dialogNavigation.activate(DialogConfig(listOf(output.track), output.track.id))
                CoroutineScope(Dispatchers.Default).launch {
                    musicPlayerInput.emit(PlayerComponent.Input.PlayNow(output.track))
                }
            }

            is DashboardComponent.Output.OnAddToQueue -> {
                if (dialogOverlay.value.child?.instance == null) {
                    val wasEmpty = playQueueManager.queueState.value.tracks.isEmpty()
                    playQueueManager.addToQueue(output.track)
                    if (wasEmpty) {
                        playQueueManager.jumpToIndex(0)
                    }
                    val updatedQueue = playQueueManager.queueState.value.tracks
                    dialogNavigation.activate(DialogConfig(updatedQueue, ""))
                    CoroutineScope(Dispatchers.Default).launch {
                        musicPlayerInput.emit(PlayerComponent.Input.UpdateTracks(updatedQueue))
                    }
                } else {
                    CoroutineScope(Dispatchers.Default).launch {
                        musicPlayerInput.emit(
                            PlayerComponent.Input.AddToQueue(output.track)
                        )
                    }
                }
            }

            is DashboardComponent.Output.OnPlayAllTracksInFolder -> {
                val firstTrackId = output.tracks.firstOrNull()?.id ?: ""
                dialogNavigation.activate(DialogConfig(output.tracks, firstTrackId))
                CoroutineScope(Dispatchers.Default).launch {
                    musicPlayerInput.emit(PlayerComponent.Input.PlayAllTracks(output.tracks))
                }
            }

            is DashboardComponent.Output.OnAddAllTracksToQueue -> {
                if (dialogOverlay.value.child?.instance == null) {
                    val wasEmpty = playQueueManager.queueState.value.tracks.isEmpty()
                    playQueueManager.addTracksToQueue(output.tracks)
                    if (wasEmpty) {
                        playQueueManager.jumpToIndex(0)
                    }
                    val updatedQueue = playQueueManager.queueState.value.tracks
                    dialogNavigation.activate(DialogConfig(updatedQueue, ""))
                    CoroutineScope(Dispatchers.Default).launch {
                        musicPlayerInput.emit(PlayerComponent.Input.UpdateTracks(updatedQueue))
                    }
                } else {
                    CoroutineScope(Dispatchers.Default).launch {
                        musicPlayerInput.emit(
                            PlayerComponent.Input.AddAllTracks(output.tracks)
                        )
                    }
                }
            }

            DashboardComponent.Output.OnLogout -> {
                navigation.replaceAll(Configuration.Login)
                CoroutineScope(Dispatchers.Main).launch {
                    kotlinx.coroutines.delay(100)
                    val currentChild = stack.value.active.instance
                    if (currentChild is MusicRoot.Child.Login) {
                        currentChild.loginComponent.viewModel.showLogoutMessage()
                    }
                }
            }
        }
    }
    private fun libraryOutput(output: LibraryComponent.Output) {
        when (output) {
            LibraryComponent.Output.NavigateToBrowseRoot -> {
                navigation.push(Configuration.Dashboard)
                CoroutineScope(Dispatchers.Default).launch {
                    browserNavigationUseCase.setSelectedMusicFolder(null)
                    browserNavigationUseCase.loadRootDirectory()
                }
            }
            is LibraryComponent.Output.NavigateToBrowseMusicFolder -> {
                navigation.push(Configuration.Dashboard)
                CoroutineScope(Dispatchers.Default).launch {
                    browserNavigationUseCase.setSelectedMusicFolder(output.musicFolder.id)
                    browserNavigationUseCase.loadRootDirectory()
                }
            }
            LibraryComponent.Output.NavigateToArtistList -> {
                navigation.push(Configuration.ArtistList)
            }
            is LibraryComponent.Output.NavigateToAlbumList -> {
                navigation.push(Configuration.AlbumList(output.sortType))
            }
            is LibraryComponent.Output.NavigateToAlbumDetail -> {
                navigation.push(Configuration.AlbumDetail(output.album.id))
            }
            is LibraryComponent.Output.NavigateToArtistDetail -> {
                navigation.push(Configuration.ArtistDetail(output.artist.id))
            }
            LibraryComponent.Output.NavigateToPlaylistList -> {
                navigation.push(Configuration.PlaylistList)
            }
            is LibraryComponent.Output.NavigateToPlaylistDetail -> {
                navigation.push(Configuration.PlaylistDetail(output.playlist.id))
            }
            LibraryComponent.Output.OnLogout -> {
                navigation.replaceAll(Configuration.Login)
                CoroutineScope(Dispatchers.Main).launch {
                    kotlinx.coroutines.delay(100)
                    val currentChild = stack.value.active.instance
                    if (currentChild is MusicRoot.Child.Login) {
                        currentChild.loginComponent.viewModel.showLogoutMessage()
                    }
                }
            }
        }
    }

    private fun artistListOutput(output: ArtistListComponent.Output) {
        when (output) {
            ArtistListComponent.Output.NavigateBack -> navigation.pop()
            is ArtistListComponent.Output.NavigateToArtistDetail -> {
                navigation.push(Configuration.ArtistDetail(output.artist.id))
            }
            is ArtistListComponent.Output.PaneOutput -> handlePaneOutput(output.output)
        }
    }

    private fun playlistListOutput(output: PlaylistListComponent.Output) {
        when (output) {
            PlaylistListComponent.Output.NavigateBack -> navigation.pop()
            is PlaylistListComponent.Output.NavigateToPlaylistDetail -> {
                navigation.push(Configuration.PlaylistDetail(output.playlist.id))
            }
            is PlaylistListComponent.Output.PaneOutput -> handlePaneOutput(output.output)
        }
    }

    private fun playlistDetailOutput(output: PlaylistDetailComponent.Output) {
        when (output) {
            PlaylistDetailComponent.Output.NavigateBack -> navigation.pop()
            is PlaylistDetailComponent.Output.OnPlayAllSelected -> handleDetailPlayAll(output.tracks)
            is PlaylistDetailComponent.Output.OnTrackSelected -> handleDetailPlayTrack(output.track, output.allTracks)
            is PlaylistDetailComponent.Output.OnAddToQueue -> handleDetailAddToQueue(output.tracks)
            is PlaylistDetailComponent.Output.OnArtistSelected -> {
                navigation.push(Configuration.ArtistDetail(output.artistId))
            }
        }
    }

    private fun albumListOutput(output: AlbumListComponent.Output) {
        when (output) {
            is AlbumListComponent.Output.NavigateToAlbumDetail -> {
                navigation.push(Configuration.AlbumDetail(output.album.id))
            }
            AlbumListComponent.Output.NavigateBack -> navigation.pop()
            is AlbumListComponent.Output.PaneOutput -> handlePaneOutput(output.output)
        }
    }

    /** Shared playback/queue handling for detail screens, whether full-screen or in the pane. */
    private fun handleDetailPlayAll(tracks: List<TrackItem>) {
        val firstTrackId = tracks.firstOrNull()?.id ?: ""
        dialogNavigation.activate(DialogConfig(tracks, firstTrackId))
        CoroutineScope(Dispatchers.Default).launch {
            musicPlayerInput.emit(PlayerComponent.Input.PlayAllTracks(tracks))
        }
    }

    private fun handleDetailPlayTrack(track: TrackItem, allTracks: List<TrackItem>) {
        dialogNavigation.activate(DialogConfig(allTracks, track.id))
        CoroutineScope(Dispatchers.Default).launch {
            musicPlayerInput.emit(PlayerComponent.Input.PlayTrack(track.id, allTracks))
        }
    }

    private fun handleDetailAddToQueue(tracks: List<TrackItem>) {
        if (dialogOverlay.value.child?.instance == null) {
            val wasEmpty = playQueueManager.queueState.value.tracks.isEmpty()
            playQueueManager.addTracksToQueue(tracks)
            if (wasEmpty) {
                playQueueManager.jumpToIndex(0)
            }
            val updatedQueue = playQueueManager.queueState.value.tracks
            dialogNavigation.activate(DialogConfig(updatedQueue, ""))
            CoroutineScope(Dispatchers.Default).launch {
                musicPlayerInput.emit(PlayerComponent.Input.UpdateTracks(updatedQueue))
            }
        } else {
            CoroutineScope(Dispatchers.Default).launch {
                musicPlayerInput.emit(PlayerComponent.Input.AddAllTracks(tracks))
            }
        }
    }

    /** Route a detail pane's bubbled output through the shared detail-playback handlers. */
    private fun handlePaneOutput(output: DetailPaneComponent.Output) {
        when (output) {
            is DetailPaneComponent.Output.PlayAll -> handleDetailPlayAll(output.tracks)
            is DetailPaneComponent.Output.PlayTrack -> handleDetailPlayTrack(output.track, output.allTracks)
            is DetailPaneComponent.Output.AddToQueue -> handleDetailAddToQueue(output.tracks)
            is DetailPaneComponent.Output.OpenAlbumListFullScreen ->
                navigation.push(Configuration.AlbumList(fm.ksub.domain.models.AlbumSortType.NAME_AZ, output.artistId))
        }
    }

    private fun albumDetailOutput(output: AlbumDetailComponent.Output) {
        when (output) {
            AlbumDetailComponent.Output.NavigateBack -> navigation.pop()
            is AlbumDetailComponent.Output.OnPlayAllSelected -> handleDetailPlayAll(output.tracks)
            is AlbumDetailComponent.Output.OnTrackSelected -> handleDetailPlayTrack(output.track, output.allTracks)
            is AlbumDetailComponent.Output.OnAddToQueue -> handleDetailAddToQueue(output.tracks)
        }
    }

    private fun artistDetailOutput(output: ArtistDetailComponent.Output) {
        when (output) {
            ArtistDetailComponent.Output.NavigateBack -> navigation.pop()
            is ArtistDetailComponent.Output.NavigateToAlbumDetail -> {
                navigation.push(Configuration.AlbumDetail(output.album.id))
            }
            is ArtistDetailComponent.Output.NavigateToArtistAlbumList -> {
                navigation.push(Configuration.AlbumList(fm.ksub.domain.models.AlbumSortType.NAME_AZ, output.artistId))
            }
            is ArtistDetailComponent.Output.OnPlayAllSelected -> handleDetailPlayAll(output.tracks)
            is ArtistDetailComponent.Output.OnTrackSelected -> handleDetailPlayTrack(output.track, output.allTracks)
            is ArtistDetailComponent.Output.OnAddToQueue -> handleDetailAddToQueue(output.tracks)
        }
    }

    private val player = childSlot(
        source = dialogNavigation,
        serializer = serializer(),
        initialConfiguration = { null },
        key = "PlayerView",
        handleBackButton = true,
        childFactory = { config, childContext ->
            PlayerComponentImpl(
                componentContext = childContext,
                mediaPlayerController = mediaPlayerController,
                playQueueManager = playQueueManager,
                trackList = config.playlist,
                selectedTrack = config.selectedTrack,
                playerInputs = musicPlayerInput,
                logger = appLogger,
                output = {
                    when (it) {
                        PlayerComponent.Output.OnPause -> Unit
                        PlayerComponent.Output.OnPlay -> Unit
                        is PlayerComponent.Output.OnTrackUpdated -> {
                            CoroutineScope(Dispatchers.Default).launch {
                                currentPlayingTrack = it.trackId
                                dashboardInput.emit(DashboardComponent.Input.TrackUpdated(it.trackId))
                            }
                        }
                    }
                })
        })

    override val childStack: Value<ChildStack<*, MusicRoot.Child>>
        get() = value()

    override val dialogOverlay: Value<ChildSlot<*, PlayerComponent>>
        get() = player

    override fun navigateBack() {
        navigation.pop()
    }

    private fun value() = stack

    @Serializable
    private sealed class Configuration {
        @Serializable
        data object Splash : Configuration()
        @Serializable
        data object Login : Configuration()
        @Serializable
        data object Dashboard : Configuration()
        @Serializable
        data object Library : Configuration()
        @Serializable
        data class AlbumList(val sortType: fm.ksub.domain.models.AlbumSortType, val artistId: String? = null) : Configuration()
        @Serializable
        data object ArtistList : Configuration()
        @Serializable
        data object PlaylistList : Configuration()
        @Serializable
        data class AlbumDetail(val albumId: String) : Configuration()
        @Serializable
        data class ArtistDetail(val artistId: String) : Configuration()
        @Serializable
        data class PlaylistDetail(val playlistId: String) : Configuration()
    }

    @Serializable
    private data class DialogConfig(
        val playlist: List<TrackItem>, val selectedTrack: String = ""
    )
}
