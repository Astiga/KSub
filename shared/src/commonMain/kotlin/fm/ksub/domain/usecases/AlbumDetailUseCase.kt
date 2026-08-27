package fm.ksub.domain.usecases

import fm.ksub.domain.models.AlbumDetail
import fm.ksub.domain.models.Track

/**
 * Use case for album detail operations.
 */
interface AlbumDetailUseCase {
    /**
     * Fetches details for a specific album.
     */
    suspend fun getAlbum(albumId: String): Result<AlbumDetail>
}
