package fm.ksub.domain.usecases

import fm.ksub.network.models.subsonic.MusicDirectoryChild
import fm.ksub.network.models.subsonic.PlaylistWithEntries
import fm.ksub.network.playlist.PlaylistApi
import fm.ksub.network.models.subsonic.PlaylistEntry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaylistDetailUseCaseTest {

    private fun createMockPlaylistApi(
        playlistToReturn: PlaylistWithEntries? = null,
        shouldFail: Boolean = false
    ): PlaylistApi {
        return object : PlaylistApi {
            override suspend fun getPlaylists(): Result<List<PlaylistEntry>> {
                return Result.success(emptyList())
            }

            override suspend fun getPlaylist(id: String): Result<PlaylistWithEntries> {
                return if (shouldFail) {
                    Result.failure(Exception("API Error"))
                } else if (playlistToReturn != null) {
                    Result.success(playlistToReturn)
                } else {
                    Result.failure(Exception("Not found"))
                }
            }

            override suspend fun createCoverArtUrl(coverArtId: String): String {
                return "http://example.com/art/$coverArtId"
            }
        }
    }

    @Test
    fun testGetPlaylistSuccess() = runTest {
        val testPlaylist = PlaylistWithEntries(
            id = "playlist1",
            name = "Test Playlist",
            coverArt = "cover1",
            songCount = 1,
            duration = 300,
            entry = listOf(
                MusicDirectoryChild(
                    id = "track1",
                    title = "Track 1",
                    artist = "Test Artist",
                    artistId = "artist1",
                    album = "Test Album",
                    duration = "300",
                    isDir = false,
                    parent = "playlist1",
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

        val mockApi = createMockPlaylistApi(playlistToReturn = testPlaylist)
        val useCase = PlaylistDetailUseCaseImpl(mockApi)

        val result = useCase.getPlaylist("playlist1")
        assertTrue(result.isSuccess)
        val playlist = result.getOrNull()!!
        assertEquals("Test Playlist", playlist.name)
        assertEquals(1, playlist.tracks.size)
        assertEquals("Track 1", playlist.tracks[0].title)
        assertEquals("http://example.com/art/cover1", playlist.coverArtUrl)
    }

    @Test
    fun testGetPlaylistFailure() = runTest {
        val mockApi = createMockPlaylistApi(shouldFail = true)
        val useCase = PlaylistDetailUseCaseImpl(mockApi)

        val result = useCase.getPlaylist("playlist1")
        assertTrue(result.isFailure)
    }
}
