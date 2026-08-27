package fm.ksub.domain.usecases

import fm.ksub.domain.models.ArtistDetail
import fm.ksub.network.artist.ArtistApi
import fm.ksub.network.album.AlbumApi
import fm.ksub.network.models.subsonic.ArtistWithAlbumsID3
import fm.ksub.network.models.subsonic.AlbumID3
import fm.ksub.network.models.subsonic.AlbumWithSongsID3
import fm.ksub.network.models.subsonic.MusicDirectoryChild
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ArtistDetailUseCaseTest {

    private fun createMockArtistApi(
        artistToReturn: ArtistWithAlbumsID3? = null,
        shouldFail: Boolean = false
    ): ArtistApi {
        return object : ArtistApi {
            override suspend fun getArtist(id: String): Result<ArtistWithAlbumsID3> {
                return if (shouldFail) Result.failure(Exception("API Error"))
                else if (artistToReturn != null) Result.success(artistToReturn)
                else Result.failure(Exception("Not found"))
            }
            override suspend fun createCoverArtUrl(coverArtId: String): String = "http://example.com/art/$coverArtId"
        }
    }

    private fun createMockAlbumApi(
        albumToReturn: AlbumWithSongsID3? = null
    ): AlbumApi {
        return object : AlbumApi {
            override suspend fun getAlbum(id: String): Result<AlbumWithSongsID3> {
                return if (albumToReturn != null) Result.success(albumToReturn)
                else Result.failure(Exception("Not found"))
            }
            override suspend fun getAlbumList2(type: String, size: Int, offset: Int): Result<List<AlbumID3>> = Result.success(emptyList())
            override suspend fun createCoverArtUrl(coverArtId: String): String = "http://example.com/art/$coverArtId"
            override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String = ""
        }
    }

    @Test
    fun testGetArtistDetailSuccess() = runTest {
        val testArtist = ArtistWithAlbumsID3(
            id = "artist1",
            name = "Test Artist",
            coverArt = "cover1",
            albumCount = 1,
            album = listOf(AlbumID3(id = "album1", name = "Test Album", artistId = "artist1"))
        )

        val mockArtistApi = createMockArtistApi(artistToReturn = testArtist)
        val mockAlbumApi = createMockAlbumApi()
        val useCase = ArtistDetailUseCaseImpl(mockArtistApi, mockAlbumApi)

        useCase.getArtistDetail("artist1")
        
        val state = useCase.state.first { it is ArtistDetailUseCase.State.Success }
        assertTrue(state is ArtistDetailUseCase.State.Success)
        assertEquals("Test Artist", state.artistDetail.name)
        assertTrue(state.artistDetail.tracks.isEmpty())
    }

    @Test
    fun testLoadSongsForAlbumFiltersByArtist() = runTest {
        val artistName = "Test Artist"
        val testArtist = ArtistWithAlbumsID3(
            id = "artist1",
            name = artistName,
            album = listOf(AlbumID3(id = "album1", name = "Test Album"))
        )
        val testAlbum = AlbumWithSongsID3(
            id = "album1",
            name = "Test Album",
            song = listOf(
                MusicDirectoryChild(
                    id = "track1",
                    isDir = false,
                    parent = "album1",
                    title = "Track 1",
                    artist = artistName,
                    album = "Test Album"
                ),
                MusicDirectoryChild(
                    id = "track2",
                    isDir = false,
                    parent = "album1",
                    title = "Track 2",
                    artist = "Other Artist",
                    album = "Test Album"
                )
            )
        )

        val mockArtistApi = createMockArtistApi(artistToReturn = testArtist)
        val mockAlbumApi = createMockAlbumApi(albumToReturn = testAlbum)
        val useCase = ArtistDetailUseCaseImpl(mockArtistApi, mockAlbumApi)

        useCase.getArtistDetail("artist1")
        useCase.loadSongsForAlbum("album1")
        
        val state = useCase.state.first { it is ArtistDetailUseCase.State.Success && it.artistDetail.tracks.isNotEmpty() }
        assertTrue(state is ArtistDetailUseCase.State.Success)
        assertEquals(1, state.artistDetail.tracks.size)
        assertEquals("Track 1", state.artistDetail.tracks[0].title)
        assertEquals(artistName, state.artistDetail.tracks[0].artist)
    }
}
