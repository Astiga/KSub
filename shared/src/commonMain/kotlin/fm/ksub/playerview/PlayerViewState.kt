package fm.ksub.playerview

import fm.ksub.domain.models.TrackItem

data class PlayerViewState(
    val trackList: List<TrackItem>,
    val playingTrackId: String = "",
    val currentPosition: Long = 0,
    val isPlaying: Boolean = false,
    val duration: Long? = null,
    val isBuffering: Boolean = false,
    val errorState: Boolean = false,
    val errorMessage: String? = null
)
