package fm.ksub.domain.usecases

import fm.ksub.domain.models.AlbumDetail
import fm.ksub.domain.models.Track
import fm.ksub.network.album.AlbumApi
import fm.ksub.network.models.subsonic.AlbumWithSongsID3
import fm.ksub.network.models.subsonic.MusicDirectoryChild
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumDetailUseCaseTest {

    private fun createMockAlbumApi(
        albumToReturn: AlbumWithSongsID3? = null,
        shouldFail: Boolean = false
    ): AlbumApi {
        return object : AlbumApi {
            override suspend fun getAlbum(id: String): Result<AlbumWithSongsID3> {
                return if (shouldFail) {
                    Result.failure(Exception("API Error"))
                } else if (albumToReturn != null) {
                    Result.success(albumToReturn)
                } else {
                    Result.failure(Exception("Not found"))
                }
            }

            override suspend fun getAlbumList2(
                type: String,
                size: Int,
                offset: Int
            ): Result<List<fm.ksub.network.models.subsonic.AlbumID3>> {
                return Result.success(emptyList())
            }

            override suspend fun createCoverArtUrl(coverArtId: String): String {
                return "http://example.com/art/$coverArtId"
            }

            override suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String {
                return "http://example.com/stream/$id"
            }
        }
    }

    @Test
    fun testGetAlbumSuccess() = runTest {
        val testAlbum = AlbumWithSongsID3(
            id = "album1",
            name = "Test Album",
            artist = "Test Artist",
            coverArt = "cover1",
            songCount = 1,
            duration = 300,
            song = listOf(
                MusicDirectoryChild(
                    id = "track1",
                    title = "Track 1",
                    artist = "Test Artist",
                    album = "Test Album",
                    duration = "300",
                    isDir = false,
                    parent = "album1",
                    suffix = "mp3",
                    contentType = "audio/mpeg",
                    size = "1000",
                    track = "1",
                    year = "2024",
                    path = "path/1",
                    bitRate = "320"
                )
            )
        )

        val mockApi = createMockAlbumApi(albumToReturn = testAlbum)
        val useCase = AlbumDetailUseCaseImpl(mockApi)

        val result = useCase.getAlbum("album1")
        assertTrue(result.isSuccess)
        val album = result.getOrNull()!!
        assertEquals("Test Album", album.name)
        assertEquals(1, album.tracks.size)
        assertEquals("Track 1", album.tracks[0].title)
        assertEquals("http://example.com/art/cover1", album.coverArtUrl)
    }

    @Test
    fun testGetAlbumFailure() = runTest {
        val mockApi = createMockAlbumApi(shouldFail = true)
        val useCase = AlbumDetailUseCaseImpl(mockApi)

        val result = useCase.getAlbum("album1")
        assertTrue(result.isFailure)
    }
}