package fm.ksub.domain.usecases

import fm.ksub.ui.common.UiText

import fm.ksub.domain.models.Album
import fm.ksub.domain.models.Artist
import fm.ksub.domain.models.ArtistDetail
import fm.ksub.domain.models.Track
import fm.ksub.network.artist.ArtistApi
import fm.ksub.network.album.AlbumApi
import fm.ksub.network.redactCredentials
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class ArtistDetailUseCaseImpl(
    private val artistApi: ArtistApi,
    private val albumApi: AlbumApi
) : ArtistDetailUseCase {

    private val _state = MutableStateFlow<ArtistDetailUseCase.State>(ArtistDetailUseCase.State.Idle)
    override val state: StateFlow<ArtistDetailUseCase.State> = _state

    override suspend fun getArtistDetail(artistId: String) {
        _state.value = ArtistDetailUseCase.State.Loading

        artistApi.getArtist(artistId).onSuccess { networkArtist ->
            val artistDetail = ArtistDetail(
                artist = Artist(
                    id = networkArtist.id,
                    name = networkArtist.name,
                    coverArtUrl = networkArtist.coverArt?.let { artistApi.createCoverArtUrl(it) },
                    albumCount = networkArtist.albumCount
                ),
                albums = networkArtist.album.map { album ->
                    Album(
                        id = album.id,
                        name = album.name,
                        artist = album.artist,
                        artistId = album.artistId,
                        coverArtUrl = album.coverArt?.let { artistApi.createCoverArtUrl(it) },
                        songCount = album.songCount ?: 0,
                        duration = album.duration ?: 0,
                        created = album.created,
                        year = album.year,
                        genre = album.genre
                    )
                },
                tracks = emptyList()
            )
            _state.value = ArtistDetailUseCase.State.Success(artistDetail)
        }.onFailure { error ->
            _state.value = ArtistDetailUseCase.State.Error(error.message?.let { UiText.Raw(it.redactCredentials()) })
        }
    }

    override suspend fun loadSongsForAlbum(albumId: String) {
        val currentState = _state.value
        if (currentState !is ArtistDetailUseCase.State.Success) return
        
        val artistName = currentState.artistDetail.name

        // Already loaded or loading?
        if (currentState.artistDetail.tracks.any { it.album == currentState.artistDetail.albums.find { a -> a.id == albumId }?.name } ||
            currentState.loadingAlbumIds.contains(albumId)) {
            return
        }

        _state.update { 
            if (it is ArtistDetailUseCase.State.Success) {
                it.copy(loadingAlbumIds = it.loadingAlbumIds + albumId)
            } else it
        }

        albumApi.getAlbum(albumId).onSuccess { networkAlbum ->
            val newTracks = networkAlbum.song
                .filter { it.artist == artistName } // Filter by artist name
                .map { child ->
                    Track(
                        id = child.id ?: "",
                        title = child.title ?: "",
                        album = child.album,
                        artist = child.artist,
                        track = child.track?.toIntOrNull(),
                        year = child.year?.toIntOrNull(),
                        genre = child.genre,
                        size = child.size?.toLongOrNull() ?: 0L,
                        contentType = child.contentType ?: "",
                        suffix = child.suffix ?: "",
                        duration = child.duration?.toIntOrNull() ?: 0,
                        bitRate = child.bitRate?.toIntOrNull() ?: 0,
                        path = child.path ?: "",
                        streamUrl = child.streamingLink,
                        coverArtUrl = child.coverArt?.let { artistApi.createCoverArtUrl(it) }
                    )
                }

            _state.update { state ->
                if (state is ArtistDetailUseCase.State.Success) {
                    val updatedTracks = (state.artistDetail.tracks + newTracks).distinctBy { it.id }
                    state.copy(
                        artistDetail = state.artistDetail.copy(tracks = updatedTracks),
                        loadingAlbumIds = state.loadingAlbumIds - albumId
                    )
                } else state
            }
        }.onFailure {
            _state.update { state ->
                if (state is ArtistDetailUseCase.State.Success) {
                    state.copy(loadingAlbumIds = state.loadingAlbumIds - albumId)
                } else state
            }
        }
    }
}
