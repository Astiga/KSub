package fm.ksub.domain.usecases

import fm.ksub.domain.models.PlaylistDetail

interface PlaylistDetailUseCase {
    suspend fun getPlaylist(playlistId: String): Result<PlaylistDetail>
}
