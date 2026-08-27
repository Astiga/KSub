package fm.ksub.player

import fm.ksub.domain.models.TrackItem

/**
 * Playback surface consumed by the player UI layer.
 *
 * [MediaPlayerController] is an `expect class`, so it cannot be substituted in tests. This
 * interface is what callers depend on, letting tests supply a plain fake.
 */
interface MediaPlayer {
    fun prepare(mediaItem: TrackItem, listener: MediaPlayerListener)

    fun setTrackList(trackList: List<TrackItem>, currentTrackId: String)

    fun playNextTrack(): Boolean

    fun playPreviousTrack(): Boolean

    fun playTrackAtIndex(index: Int): Boolean

    fun start()

    fun pause()

    fun getCurrentPosition(): Long?

    fun getDuration(): Long?

    /** Seeks to an absolute position in the current track, in milliseconds. */
    fun seekTo(positionMillis: Long)

    fun isPlaying(): Boolean

    fun getCurrentTrack(): TrackItem?
}
