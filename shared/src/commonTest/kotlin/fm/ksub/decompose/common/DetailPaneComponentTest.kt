package fm.ksub.decompose.common

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import fm.ksub.ui.albums.detail.AlbumDetailState
import fm.ksub.ui.albums.detail.AlbumDetailViewModel
import fm.ksub.ui.artists.detail.ArtistDetailState
import fm.ksub.ui.artists.detail.ArtistDetailViewModel
import fm.ksub.ui.playlists.detail.PlaylistDetailState
import fm.ksub.ui.playlists.detail.PlaylistDetailViewModel
import fm.ksub.decompose.albums.detail.AlbumDetailComponent
import fm.ksub.decompose.artists.detail.ArtistDetailComponent
import fm.ksub.decompose.playlists.detail.PlaylistDetailComponent
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DetailPaneComponentTest {

    private lateinit var lifecycle: LifecycleRegistry
    private lateinit var context: DefaultComponentContext
    private val outputs = mutableListOf<DetailPaneComponent.Output>()
    private var capturedCallbacks: DetailPaneCallbacks? = null

    private val fakeFactory = DetailPaneChildFactory { config, _, callbacks ->
        capturedCallbacks = callbacks
        when (config) {
            is DetailPaneConfig.None -> DetailPaneComponent.Child.Empty
            is DetailPaneConfig.Album -> DetailPaneComponent.Child.Album(FakeAlbumComponent())
            is DetailPaneConfig.Artist -> DetailPaneComponent.Child.Artist(FakeArtistComponent())
            is DetailPaneConfig.Playlist -> DetailPaneComponent.Child.Playlist(FakePlaylistComponent())
        }
    }

    @BeforeTest
    fun setup() {
        lifecycle = LifecycleRegistry()
        context = DefaultComponentContext(lifecycle)
        lifecycle.resume()
        outputs.clear()
        capturedCallbacks = null
    }

    @AfterTest
    fun tearDown() {
        lifecycle.destroy()
    }

    private fun newComponent() = DetailPaneComponentImpl(
        componentContext = context,
        output = { outputs.add(it) },
        childFactory = fakeFactory,
    )

    private fun activeConfig(c: DetailPaneComponent) = c.childStack.value.active.configuration

    @Test
    fun showActivatesMatchingChildAsOnlyEntry() {
        val component = newComponent()

        component.show(DetailPaneConfig.Album("a1"))

        assertTrue(component.isActive.value)
        assertFalse(component.canGoBack.value)
        assertEquals(DetailPaneConfig.Album("a1"), activeConfig(component))
    }

    @Test
    fun showReplacesActiveSelectionWithoutStacking() {
        val component = newComponent()

        component.show(DetailPaneConfig.Album("a1"))
        component.show(DetailPaneConfig.Album("a2"))

        assertFalse(component.canGoBack.value)
        assertEquals(DetailPaneConfig.Album("a2"), activeConfig(component))
    }

    @Test
    fun artistNavigateToAlbumDetailPushesAlbumChild() {
        val component = newComponent()
        component.show(DetailPaneConfig.Artist("artist1"))

        capturedCallbacks!!.onArtistOutput(
            ArtistDetailComponent.Output.NavigateToAlbumDetail(album("album1"))
        )

        assertTrue(component.canGoBack.value)
        assertEquals(DetailPaneConfig.Album("album1"), activeConfig(component))
    }

    @Test
    fun playlistOnArtistSelectedPushesArtistChild() {
        val component = newComponent()
        component.show(DetailPaneConfig.Playlist("p1"))

        capturedCallbacks!!.onPlaylistOutput(
            PlaylistDetailComponent.Output.OnArtistSelected("artist9")
        )

        assertTrue(component.canGoBack.value)
        assertEquals(DetailPaneConfig.Artist("artist9"), activeConfig(component))
    }

    @Test
    fun backPopsNestedChildAndRestoresDepthOne() {
        val component = newComponent()
        component.show(DetailPaneConfig.Artist("artist1"))
        capturedCallbacks!!.onArtistOutput(
            ArtistDetailComponent.Output.NavigateToAlbumDetail(album("album1"))
        )

        component.back()

        assertFalse(component.canGoBack.value)
        assertTrue(component.isActive.value)
        assertEquals(DetailPaneConfig.Artist("artist1"), activeConfig(component))
    }

    @Test
    fun collapseEmptiesStackAndDeactivates() {
        val component = newComponent()
        component.show(DetailPaneConfig.Album("a1"))

        component.collapse()

        assertFalse(component.isActive.value)
        assertFalse(component.canGoBack.value)
        assertEquals(DetailPaneConfig.None, activeConfig(component))
    }

    @Test
    fun navigateToArtistAlbumListBubblesUpAsPaneOutput() {
        val component = newComponent()
        component.show(DetailPaneConfig.Artist("artist1"))

        capturedCallbacks!!.onArtistOutput(
            ArtistDetailComponent.Output.NavigateToArtistAlbumList("artist1")
        )

        // O1: not handled in-pane -> stays on the artist detail, bubbles to host.
        assertEquals(DetailPaneConfig.Artist("artist1"), activeConfig(component))
        assertEquals(
            listOf<DetailPaneComponent.Output>(
                DetailPaneComponent.Output.OpenAlbumListFullScreen("artist1")
            ),
            outputs
        )
    }

    @Test
    fun playbackChildOutputsBubbleUp() {
        val component = newComponent()
        component.show(DetailPaneConfig.Album("a1"))

        capturedCallbacks!!.onAlbumOutput(AlbumDetailComponent.Output.OnPlayAllSelected(emptyList()))
        capturedCallbacks!!.onAlbumOutput(AlbumDetailComponent.Output.OnAddToQueue(emptyList()))

        assertEquals(
            listOf(
                DetailPaneComponent.Output.PlayAll(emptyList()),
                DetailPaneComponent.Output.AddToQueue(emptyList()),
            ),
            outputs
        )
    }

    private fun album(id: String) = Album(
        id = id,
        name = "Album $id",
        artist = "Artist",
        artistId = "artist1",
        coverArtUrl = null,
        songCount = 0,
        duration = 0,
        created = "2023-01-01",
        year = null,
        genre = null,
    )

    // --- Minimal stub components: the pane never reads their viewModels in these tests. ---

    private class FakeAlbumComponent : AlbumDetailComponent {
        override val viewModel = object : AlbumDetailViewModel() {
            override val state: StateFlow<AlbumDetailState> =
                MutableStateFlow(AlbumDetailState.Initial)
            override val onOutput: (AlbumDetailComponent.Output) -> Unit = {}
            override fun loadAlbum(albumId: String) {}
            override fun playAll() {}
            override fun addToQueue() {}
            override fun playTrack(track: Track) {}
            override fun retry() {}
        }
        override fun onOutput(output: AlbumDetailComponent.Output) {}
    }

    private class FakeArtistComponent : ArtistDetailComponent {
        override val viewModel = object : ArtistDetailViewModel() {
            override val state: StateFlow<ArtistDetailState> =
                MutableStateFlow(ArtistDetailState.Initial)
            override val onOutput: (ArtistDetailComponent.Output) -> Unit = {}
            override fun loadArtist(artistId: String) {}
            override fun playAll() {}
            override fun addToQueue() {}
            override fun playTrack(track: Track) {}
            override fun onAlbumClick(album: Album) {}
            override fun onSeeAllAlbumsClick() {}
            override fun loadMoreSongs() {}
            override fun retry() {}
        }
        override fun onOutput(output: ArtistDetailComponent.Output) {}
    }

    private class FakePlaylistComponent : PlaylistDetailComponent {
        override val viewModel = object : PlaylistDetailViewModel() {
            override val state: StateFlow<PlaylistDetailState> =
                MutableStateFlow(PlaylistDetailState.Initial)
            override val onOutput: (PlaylistDetailComponent.Output) -> Unit = {}
            override fun loadPlaylist(playlistId: String) {}
            override fun playAll() {}
            override fun addToQueue() {}
            override fun playTrack(track: Track) {}
            override fun retry() {}
        }
        override fun onOutput(output: PlaylistDetailComponent.Output) {}
    }
}
