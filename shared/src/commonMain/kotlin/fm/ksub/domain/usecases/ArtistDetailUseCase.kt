package fm.ksub.domain.usecases

import fm.ksub.ui.common.UiText
import fm.ksub.domain.models.ArtistDetail
import kotlinx.coroutines.flow.StateFlow

interface ArtistDetailUseCase {
    val state: StateFlow<State>

    sealed class State {
        object Idle : State()
        object Loading : State()
        data class Success(
            val artistDetail: ArtistDetail,
            val loadingAlbumIds: Set<String> = emptySet()
        ) : State()
        data class Error(val message: UiText?) : State()
    }

    suspend fun getArtistDetail(artistId: String)
    suspend fun loadSongsForAlbum(albumId: String)
}
