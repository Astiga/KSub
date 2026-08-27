package fm.ksub.network.browser

import fm.ksub.network.models.subsonic.Directory
import fm.ksub.network.models.subsonic.GetIndexes
import fm.ksub.network.models.subsonic.MusicFolder
import fm.ksub.network.models.subsonic.SubsonicResponse

interface BrowserApi {
    suspend fun getMusicFolders(): Result<List<MusicFolder?>>
    suspend fun getIndexes(): Result<SubsonicResponse<GetIndexes?>>
    suspend fun getMusicDirectory(id: String): Result<Directory>
    suspend fun createStreamLink(id: String, maxBitRate: String, endpoint: String): String
    suspend fun createArtUrl(id: String): String
}
