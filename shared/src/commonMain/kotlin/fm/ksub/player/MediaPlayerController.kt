package fm.ksub.player

import fm.ksub.domain.models.TrackItem
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.logging.AppLogger
import fm.ksub.utils.PlatformContext

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect class MediaPlayerController(
    platformContext: PlatformContext,
    playQueueManager: PlayQueueManager,
    logger: AppLogger
) : MediaPlayer {
    override fun prepare(
        mediaItem: TrackItem,
        listener: MediaPlayerListener
    )

    override fun setTrackList(trackList: List<TrackItem>, currentTrackId: String)

    override fun playNextTrack(): Boolean

    override fun playPreviousTrack(): Boolean

    override fun playTrackAtIndex(index: Int): Boolean

    override fun start()

    override fun pause()

    override fun getCurrentPosition(): Long?

    override fun getDuration(): Long?

    override fun seekTo(positionMillis: Long)

    override fun isPlaying(): Boolean

    override fun getCurrentTrack(): TrackItem?
}
