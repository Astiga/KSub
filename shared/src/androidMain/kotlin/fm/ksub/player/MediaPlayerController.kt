package fm.ksub.player

import android.annotation.SuppressLint
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Player.STATE_READY
import androidx.media3.common.MediaItem
import fm.ksub.domain.models.TrackItem
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.logging.AppLogger
import fm.ksub.network.redactCredentials
import fm.ksub.player.notification.MediaService
import fm.ksub.player.notification.PlayerServiceLocator
import fm.ksub.player.notification.toMediaItem
import fm.ksub.utils.PlatformContext
import kotlinx.coroutines.*

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class MediaPlayerController actual constructor(
    val platformContext: PlatformContext,
    private val playQueueManager: PlayQueueManager,
    private val logger: AppLogger
) : MediaPlayer {
    private val player = PlayerServiceLocator.exoPlayer

    private var currentListener: MediaPlayerListener? = null

    // Event-driven position tracking
    private val positionUpdateScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var positionUpdateJob: Job? = null

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    startMediaServiceIfNeeded()
                    startPositionUpdates()
                } else {
                    stopPositionUpdates()
                }
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                super.onMediaItemTransition(mediaItem, reason)
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    playNextTrack()
                }
            }
        })
    }

    private fun startPositionUpdates() {
        stopPositionUpdates() // Ensure no duplicate jobs
        positionUpdateJob = positionUpdateScope.launch {
            while (isActive && player.isPlaying) {
                try {
                    val position = player.currentPosition
                    val duration = player.duration.takeIf { it > 0 }
                    currentListener?.onPositionChanged(position, duration)
                    delay(100) // Update every 100ms during playback
                } catch (e: Exception) {
                    // Handle any exceptions gracefully
                    break
                }
            }
        }
    }

    private fun stopPositionUpdates() {
        positionUpdateJob?.cancel()
        positionUpdateJob = null
    }

    actual override fun setTrackList(trackList: List<TrackItem>, currentTrackId: String) {
        playQueueManager.setQueue(trackList, currentTrackId)
    }

    actual override fun playNextTrack(): Boolean {
        val nextTrack = playQueueManager.moveToNext() ?: return false

        currentListener?.onTrackChanged(nextTrack.id)
        prepare(nextTrack, currentListener ?: return false)
        return true
    }

    actual override fun playPreviousTrack(): Boolean {
        val previousTrack = playQueueManager.moveToPrevious() ?: return false

        currentListener?.onTrackChanged(previousTrack.id)
        prepare(previousTrack, currentListener ?: return false)
        return true
    }

    actual override fun playTrackAtIndex(index: Int): Boolean {
        val track = playQueueManager.jumpToIndex(index) ?: return false

        currentListener?.onTrackChanged(track.id)
        prepare(track, currentListener ?: return false)
        return true
    }

    actual override fun getCurrentTrack(): TrackItem? {
        return playQueueManager.getCurrentTrack()
    }

    @SuppressLint("UnsafeOptInUsageError")
    private fun startMediaServiceIfNeeded() {
        if (MediaService.isRunning) return
        val intent = Intent(platformContext.applicationContext, MediaService::class.java)
        ContextCompat.startForegroundService(platformContext.applicationContext, intent)
    }

    /**
     * The diagnostic string for a playback failure, safe to log and to show.
     *
     * The current media URI is the credentialed stream URL, and Media3 error and cause messages can
     * embed it too, so the whole string is redacted once here rather than at each interpolation.
     * Both [Player.Listener] callbacks build the same text; keeping it in one place is what stops
     * the two drifting apart again.
     */
    @SuppressLint("UnsafeOptInUsageError")
    private fun describePlaybackError(error: PlaybackException): String = buildString {
        append("Android playback error: ${error.message ?: "Unknown error"}")
        error.cause?.let { cause ->
            append(" Cause: ${cause.message}")
        }
        player.currentMediaItem?.localConfiguration?.uri?.let { uri ->
            append(" URL: $uri")
        }
        append(" (Code: ${error.errorCode})")
    }.redactCredentials()

    private var playerListener: Player.Listener? = null

    actual override fun prepare(mediaItem: TrackItem, listener: MediaPlayerListener) {
        this.currentListener = listener
        
        logger.info("MediaPlayerController", "Preparing track: ${mediaItem.name}")

        playerListener?.let { player.removeListener(it) }
        playerListener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                super.onPlayerError(error)
                val detailedError = describePlaybackError(error)
                logger.error("MediaPlayerController", detailedError)
                listener.onBufferingStateChanged(false)
                listener.onError(detailedError)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                super.onPlaybackStateChanged(playbackState)
                when (playbackState) {
                    STATE_READY -> {
                        listener.onReady()
                        listener.onBufferingStateChanged(false)
                        // Emit duration when ready
                        val duration = player.duration.takeIf { it > 0 }
                        duration?.let { listener.onDurationChanged(it) }
                    }

                    STATE_ENDED -> {
                        val nextTrackPlayed = playNextTrack()

                        if (!nextTrackPlayed) {
                            listener.onAudioCompleted()
                        }
                    }
                }
            }

            override fun onPlayerErrorChanged(error: PlaybackException?) {
                super.onPlayerErrorChanged(error)
                if (error != null) {
                    val detailedError = describePlaybackError(error)
                    logger.error("MediaPlayerController", detailedError)
                    listener.onBufferingStateChanged(false)
                    listener.onError(detailedError)
                } else {
                    listener.onError()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                super.onIsPlayingChanged(isPlaying)
                listener.onPlaybackStateChanged(isPlaying)

                // Emit specific playback events
                if (isPlaying) {
                    startMediaServiceIfNeeded()
                    listener.onPlaybackStarted()
                } else {
                    listener.onPlaybackPaused()
                }
            }

            override fun onIsLoadingChanged(isLoading: Boolean) {
                super.onIsLoadingChanged(isLoading)
                listener.onBufferingStateChanged(isLoading)
            }
        }

        listener.onBufferingStateChanged(true)

        player.addListener(playerListener!!)
        player.setMediaItem(mediaItem.toMediaItem())
        player.prepare()
        player.play()
    }

    actual override fun start() {
        player.play()
    }

    actual override fun pause() {
        if (player.isPlaying)
            player.pause()
    }

    actual override fun seekTo(positionMillis: Long) {
        player.seekTo(positionMillis)
        // Emit seek completed event
        currentListener?.onSeekCompleted(positionMillis)
    }

    actual override fun getCurrentPosition(): Long? {
        return player.currentPosition
    }

    actual override fun getDuration(): Long? {
        return player.duration
    }

    actual override fun isPlaying(): Boolean {
        return player.isPlaying
    }
}