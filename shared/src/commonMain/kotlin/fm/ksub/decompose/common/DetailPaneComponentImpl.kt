package fm.ksub.decompose.common

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.push
import com.arkivanov.decompose.router.stack.replaceAll
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import fm.ksub.decompose.albums.detail.AlbumDetailComponent
import fm.ksub.decompose.albums.detail.AlbumDetailComponentImpl
import fm.ksub.decompose.artists.detail.ArtistDetailComponent
import fm.ksub.decompose.artists.detail.ArtistDetailComponentImpl
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponentImpl
import kotlinx.serialization.serializer

class DetailPaneComponentImpl(
    componentContext: ComponentContext,
    private val output: (DetailPaneComponent.Output) -> Unit,
    private val childFactory: DetailPaneChildFactory = DetailPaneChildFactory(::defaultChild),
) : DetailPaneComponent, ComponentContext by componentContext {

    private val navigation = StackNavigation<DetailPaneConfig>()

    private val callbacks = DetailPaneCallbacks(
        onAlbumOutput = ::handleAlbumOutput,
        onArtistOutput = ::handleArtistOutput,
        onPlaylistOutput = ::handlePlaylistOutput,
    )

    override val childStack: Value<ChildStack<*, DetailPaneComponent.Child>> = childStack(
        source = navigation,
        serializer = serializer<DetailPaneConfig>(),
        key = "DetailPaneStack",
        initialConfiguration = DetailPaneConfig.None,
        handleBackButton = false,
        childFactory = { config, ctx ->
            if (config is DetailPaneConfig.None) {
                DetailPaneComponent.Child.Empty
            } else {
                childFactory.create(config, ctx, callbacks)
            }
        },
    )

    private val _isActive = MutableValue(false)
    override val isActive: Value<Boolean> = _isActive

    private val _canGoBack = MutableValue(false)
    override val canGoBack: Value<Boolean> = _canGoBack

    init {
        childStack.subscribe { stack ->
            val active = stack.active.configuration != DetailPaneConfig.None
            _isActive.value = active
            _canGoBack.value = active && stack.backStack.isNotEmpty()
        }
    }

    override fun show(config: DetailPaneConfig) {
        navigation.replaceAll(config)
    }

    override fun back() {
        // Guard on the live stack rather than the cached MutableValue, so a stale observer can never
        // make this a no-op.
        val stack = childStack.value
        if (stack.active.configuration != DetailPaneConfig.None && stack.backStack.isNotEmpty()) {
            navigation.pop()
        }
    }

    override fun collapse() {
        navigation.replaceAll(DetailPaneConfig.None)
    }

    private fun handleAlbumOutput(o: AlbumDetailComponent.Output) {
        when (o) {
            AlbumDetailComponent.Output.NavigateBack -> back()
            is AlbumDetailComponent.Output.OnPlayAllSelected ->
                output(DetailPaneComponent.Output.PlayAll(o.tracks))
            is AlbumDetailComponent.Output.OnTrackSelected ->
                output(DetailPaneComponent.Output.PlayTrack(o.track, o.allTracks))
            is AlbumDetailComponent.Output.OnAddToQueue ->
                output(DetailPaneComponent.Output.AddToQueue(o.tracks))
        }
    }

    private fun handleArtistOutput(o: ArtistDetailComponent.Output) {
        when (o) {
            ArtistDetailComponent.Output.NavigateBack -> back()
            is ArtistDetailComponent.Output.NavigateToAlbumDetail ->
                navigation.push(DetailPaneConfig.Album(o.album.id))
            is ArtistDetailComponent.Output.NavigateToArtistAlbumList ->
                output(DetailPaneComponent.Output.OpenAlbumListFullScreen(o.artistId))
            is ArtistDetailComponent.Output.OnPlayAllSelected ->
                output(DetailPaneComponent.Output.PlayAll(o.tracks))
            is ArtistDetailComponent.Output.OnTrackSelected ->
                output(DetailPaneComponent.Output.PlayTrack(o.track, o.allTracks))
            is ArtistDetailComponent.Output.OnAddToQueue ->
                output(DetailPaneComponent.Output.AddToQueue(o.tracks))
        }
    }

    private fun handlePlaylistOutput(o: PlaylistDetailComponent.Output) {
        when (o) {
            PlaylistDetailComponent.Output.NavigateBack -> back()
            is PlaylistDetailComponent.Output.OnArtistSelected ->
                navigation.push(DetailPaneConfig.Artist(o.artistId))
            is PlaylistDetailComponent.Output.OnPlayAllSelected ->
                output(DetailPaneComponent.Output.PlayAll(o.tracks))
            is PlaylistDetailComponent.Output.OnTrackSelected ->
                output(DetailPaneComponent.Output.PlayTrack(o.track, o.allTracks))
            is PlaylistDetailComponent.Output.OnAddToQueue ->
                output(DetailPaneComponent.Output.AddToQueue(o.tracks))
        }
    }
}

/** Production child factory: builds the real Koin-backed detail components. */
private fun defaultChild(
    config: DetailPaneConfig,
    componentContext: ComponentContext,
    callbacks: DetailPaneCallbacks,
): DetailPaneComponent.Child = when (config) {
    is DetailPaneConfig.None -> DetailPaneComponent.Child.Empty
    is DetailPaneConfig.Album -> DetailPaneComponent.Child.Album(
        AlbumDetailComponentImpl(componentContext, config.id, callbacks.onAlbumOutput)
    )
    is DetailPaneConfig.Artist -> DetailPaneComponent.Child.Artist(
        ArtistDetailComponentImpl(componentContext, config.id, callbacks.onArtistOutput)
    )
    is DetailPaneConfig.Playlist -> DetailPaneComponent.Child.Playlist(
        PlaylistDetailComponentImpl(componentContext, config.id, callbacks.onPlaylistOutput)
    )
}
