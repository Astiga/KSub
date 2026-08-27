package fm.ksub.player

import fm.ksub.domain.models.TrackItem
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.logging.AppLogger
import fm.ksub.network.redactCredentials
import fm.ksub.utils.PlatformContext
import kotlinx.cinterop.*
import platform.AVFAudio.*
import platform.AVFoundation.*
import platform.CoreMedia.CMTime
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMake
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.*
import platform.MediaPlayer.*
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIImage
import platform.darwin.NSEC_PER_SEC
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalForeignApi::class)
actual class MediaPlayerController actual constructor(
    val platformContext: PlatformContext,
    private val playQueueManager: PlayQueueManager,
    private val logger: AppLogger
) : MediaPlayer {

    private var timeObserver: Any? = null
    private var notificationObserver: Any? = null
    private var positionTimer: NSTimer? = null
    private val player: AVPlayer = AVPlayer()
    private var listener: MediaPlayerListener? = null
    private var currentTrack: TrackItem? = null
    private var hasNotifiedReady: Boolean = false

    actual override fun setTrackList(trackList: List<TrackItem>, currentTrackId: String) {
        logger.info(TAG, "setTrackList() called with ${trackList.size} tracks")

        playQueueManager.setQueue(trackList, currentTrackId)
    }

    actual override fun playNextTrack(): Boolean {
        logger.info(TAG, "playNextTrack() called")

        val nextTrack = playQueueManager.moveToNext()
        if (nextTrack == null) {
            logger.warn(TAG, "playNextTrack() failed - no next track available")
            return false
        }

        logger.info(TAG, "playNextTrack() moving to track: ${nextTrack.name}")
        listener?.onTrackChanged(nextTrack.id)

        prepare(nextTrack, listener ?: return false)
        return true
    }

    actual override fun playPreviousTrack(): Boolean {
        val previousTrack = playQueueManager.moveToPrevious() ?: return false

        listener?.onTrackChanged(previousTrack.id)

        prepare(previousTrack, listener ?: return false)
        return true
    }

    actual override fun playTrackAtIndex(index: Int): Boolean {
        logger.info(TAG, "playTrackAtIndex() called with index: $index")

        val track = playQueueManager.jumpToIndex(index)
        if (track == null) {
            logger.warn(TAG, "playTrackAtIndex() failed - invalid index")
            return false
        }

        logger.info(TAG, "playTrackAtIndex() moving to track: ${track.name}")
        listener?.onTrackChanged(track.id)

        prepare(track, listener ?: return false)
        return true
    }

    actual override fun getCurrentTrack(): TrackItem? {
        currentTrack?.let { return it }

        return playQueueManager.getCurrentTrack()
    }

    private fun startPositionUpdates() {
        stopPositionUpdates() // Ensure no duplicate timers
        positionTimer = NSTimer.scheduledTimerWithTimeInterval(0.1, repeats = true) { _ ->
            if (isPlaying()) {
                val position = getCurrentPosition() ?: 0L
                val duration = getDuration()?.takeIf { it > 0 }
                listener?.onPositionChanged(position, duration)
            }
        }
    }

    private fun stopPositionUpdates() {
        positionTimer?.invalidate()
        positionTimer = null
    }

    private val nowPlayingInfoCenter = MPNowPlayingInfoCenter.defaultCenter()
    private val remoteCommandCenter = MPRemoteCommandCenter.sharedCommandCenter()
    val nowPlayingInfo = mutableMapOf<String, Any>()

    private var backgroundObserver: Any? = null
    private var foregroundObserver: Any? = null

    init {
        setUpAudioSession()
        setupRemoteCommands()
        setupLifecycleObservers()
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun setUpAudioSession() {
        memScoped {
            val audioSession = AVAudioSession.sharedInstance()
            val errorPtr = alloc<ObjCObjectVar<NSError?>>()

            // Playback rejects AllowBluetooth (HFP), AllowAirPlay and DefaultToSpeaker
            // (OSStatus -50): those are only valid for PlayAndRecord/Record. Bluetooth A2DP
            // and AirPlay routing are enabled implicitly for Playback, so pass no options.
            if (!audioSession.setCategory(
                    category = AVAudioSessionCategoryPlayback,
                    mode = AVAudioSessionModeDefault,
                    options = 0u,
                    error = errorPtr.ptr
                )
            ) {
                errorPtr.value?.let { error ->
                    logger.error(TAG, "Error setting audio session category: ${error.localizedDescription}")
                }
                return@memScoped
            }

            val activated = audioSession.setActive(active = true, withOptions = 0u, error = errorPtr.ptr)
            if (activated) {
                logger.info(TAG, "Audio session activated successfully")
            } else {
                errorPtr.value?.let { error ->
                    logger.error(TAG, "Error activating audio session: ${error.localizedDescription}")
                }
            }
            NSNotificationCenter.defaultCenter().addObserverForName(
                name = "AVAudioSessionInterruptionNotification",
                `object` = audioSession,
                queue = NSOperationQueue.mainQueue(),
                usingBlock = { notification: NSNotification? ->
                    notification?.userInfo?.let { userInfo ->
                        val interruptionType = userInfo[AVAudioSessionInterruptionTypeKey] as? NSNumber
                        val typeValue = interruptionType?.unsignedLongValue
                        when (typeValue) {
                            AVAudioSessionInterruptionTypeBegan.toULong() -> pause()
                            AVAudioSessionInterruptionTypeEnded.toULong() -> {
                                val options = userInfo[AVAudioSessionInterruptionOptionKey] as? NSNumber
                                if (options?.unsignedLongValue == AVAudioSessionInterruptionOptionShouldResume.toULong()) {
                                    start()
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    private fun setupRemoteCommands() {
        remoteCommandCenter.playCommand.setEnabled(true)
        remoteCommandCenter.playCommand.addTargetWithHandler { event: MPRemoteCommandEvent? ->
            if (!isPlaying()) {
                start()
                MPRemoteCommandHandlerStatusSuccess
            } else {
                MPRemoteCommandHandlerStatusCommandFailed
            }
        }

        remoteCommandCenter.pauseCommand.setEnabled(true)
        remoteCommandCenter.pauseCommand.addTargetWithHandler { event: MPRemoteCommandEvent? ->
            if (isPlaying()) {
                pause()
                MPRemoteCommandHandlerStatusSuccess
            } else {
                MPRemoteCommandHandlerStatusCommandFailed
            }
        }

        remoteCommandCenter.togglePlayPauseCommand.setEnabled(true)
        remoteCommandCenter.togglePlayPauseCommand.addTargetWithHandler { event: MPRemoteCommandEvent? ->
            if (isPlaying()) pause() else start()
            MPRemoteCommandHandlerStatusSuccess
        }

        remoteCommandCenter.skipForwardCommand.setEnabled(true)
        remoteCommandCenter.skipForwardCommand.preferredIntervals = NSArray.arrayWithObject(NSNumber(double = 15.0))
        remoteCommandCenter.skipForwardCommand.addTargetWithHandler { event: MPRemoteCommandEvent? ->
            val seconds = (event as? MPSkipIntervalCommandEvent)?.interval ?: 15.0
            val current = getCurrentPosition()?.toDouble()?.div(1000) ?: 0.0
            seekTo(((current + seconds) * 1000).toLong())
            MPRemoteCommandHandlerStatusSuccess
        }

        remoteCommandCenter.skipBackwardCommand.setEnabled(true)
        remoteCommandCenter.skipBackwardCommand.preferredIntervals = NSArray.arrayWithObject(NSNumber(double = 15.0))
        remoteCommandCenter.skipBackwardCommand.addTargetWithHandler { event: MPRemoteCommandEvent? ->
            val seconds = (event as? MPSkipIntervalCommandEvent)?.interval ?: 15.0
            val current = getCurrentPosition()?.toDouble()?.div(1000) ?: 0.0
            seekTo(((current - seconds).coerceAtLeast(0.0) * 1000).toLong())
            MPRemoteCommandHandlerStatusSuccess
        }

        remoteCommandCenter.nextTrackCommand.setEnabled(true)
        remoteCommandCenter.nextTrackCommand.addTargetWithHandler { event: MPRemoteCommandEvent? ->
            if (playNextTrack()) {
                MPRemoteCommandHandlerStatusSuccess
            } else {
                MPRemoteCommandHandlerStatusCommandFailed
            }
        }

        remoteCommandCenter.previousTrackCommand.setEnabled(true)
        remoteCommandCenter.previousTrackCommand.addTargetWithHandler { event: MPRemoteCommandEvent? ->
            if (playPreviousTrack()) {
                MPRemoteCommandHandlerStatusSuccess
            } else {
                MPRemoteCommandHandlerStatusCommandFailed
            }
        }
    }

    private fun updateNowPlayingInfo(track: TrackItem) {
        nowPlayingInfo.apply {
            this[MPMediaItemPropertyTitle] = track.name
            this[MPMediaItemPropertyArtist] = track.artists.joinToString(", ") { it.name }
            this[MPMediaItemPropertyAlbumTitle] = track.album
            this[MPMediaItemPropertyPlaybackDuration] = getDuration()?.toDouble()?.div(1000) ?: 0.0
            this[MPNowPlayingInfoPropertyElapsedPlaybackTime] = getCurrentPosition()?.toDouble()?.div(1000) ?: 0.0
            this[MPNowPlayingInfoPropertyPlaybackRate] = if (isPlaying()) 1.0 else 0.0
        }

        UIImage.imageNamed("AppIcon")?.let { placeholderImage ->
            nowPlayingInfo[MPMediaItemPropertyArtwork] =
                MPMediaItemArtwork(boundsSize = placeholderImage.size) { _ -> placeholderImage }
        }

        nowPlayingInfoCenter.nowPlayingInfo = nowPlayingInfo.toMap()

        loadAlbumArtwork(track.albumImageUrl)
    }

    private fun loadAlbumArtwork(urlString: String) {
        NSURL.URLWithString(urlString)?.let { url ->
            NSURLSession.sharedSession().dataTaskWithURL(url) { data, _, error ->
                if (error == null && data != null) {
                    UIImage.imageWithData(data)?.let { image ->
                        nowPlayingInfo[MPMediaItemPropertyArtwork] =
                            MPMediaItemArtwork(boundsSize = image.size) { _ -> image }

                        NSOperationQueue.mainQueue().addOperationWithBlock {
                            nowPlayingInfoCenter.nowPlayingInfo = nowPlayingInfo.toMap()
                        }
                    }
                }
            }.resume()
        }
    }

    actual override fun prepare(mediaItem: TrackItem, listener: MediaPlayerListener) {
        this.listener = listener
        this.currentTrack = mediaItem
        this.hasNotifiedReady = false


        val url = NSURL.URLWithString(mediaItem.previewUrl)
        if (url == null) {
            logger.error(TAG, "ERROR - Failed to create NSURL from: ${mediaItem.previewUrl.redactCredentials()}")
            listener.onError()
            return
        }

        ensureAudioSessionActive()

        player.pause()

        if (timeObserver != null) {
            player.removeTimeObserver(timeObserver!!)
            timeObserver = null
        }

        // Subsonic stream URLs carry no file extension, so AVFoundation can't identify a
        // raw FLAC stream from the server's content-type and fails with -11828 ("Cannot
        // Open"). Hand it an explicit MIME type so it selects the FLAC parser. Other formats
        // already resolve from the server response, so leave their path unchanged.
        val assetOptions: Map<Any?, *>? = if (mediaItem.fileType.equals(FLAC_SUFFIX, ignoreCase = true)) {
            mapOf<Any?, Any?>(AV_URL_ASSET_OUT_OF_BAND_MIME_TYPE_KEY to FLAC_MIME_TYPE)
        } else {
            null
        }
        val asset = AVURLAsset(uRL = url, options = assetOptions)

        val newPlayerItem = AVPlayerItem(asset = asset)

        player.replaceCurrentItemWithPlayerItem(newPlayerItem)

        startTimeObserver()

        player.play()

        listener.onBufferingStateChanged(true)
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun ensureAudioSessionActive() {
        memScoped {
            val audioSession = AVAudioSession.sharedInstance()
            val errorPtr = alloc<ObjCObjectVar<NSError?>>()

            val activated = audioSession.setActive(active = true, withOptions = 0u, error = errorPtr.ptr)
            if (activated) {
                logger.info(TAG, "Audio session activated successfully (ensureAudioSessionActive)")
            } else {
                errorPtr.value?.let { error ->
                    logger.error(TAG, "ERROR - Failed to activate audio session: ${error.localizedDescription}")
                }
            }
        }
    }

    private val observer: (CValue<CMTime>) -> Unit = { currentTime ->
        val currentItem = player.currentItem
        val isLikelyToKeepUp = currentItem?.isPlaybackLikelyToKeepUp() == true

        // Check for errors
        currentItem?.let { item ->
            if (item.status == AVPlayerItemStatusFailed) {
                item.error?.let { error ->
                    val detailedError = "Playback failed: ${error.localizedDescription} (${error.domain}:${error.code})"
                    logger.error(TAG, "*** PLAYBACK ERROR *** $detailedError")
                    listener?.onError(detailedError)
                    return@let
                }
            }
        }

        // Handle ready vs buffering states
        if (isLikelyToKeepUp) {
            // Only notify ready state once per track
            if (!hasNotifiedReady) {
                listener?.onReady()
                hasNotifiedReady = true

                // Emit duration when first ready
                val duration = getDuration()?.takeIf { it > 0 }
                duration?.let { listener?.onDurationChanged(it) }
            }

            listener?.onBufferingStateChanged(false)
            listener?.onPlaybackStateChanged(isPlaying())
        } else {
            listener?.onBufferingStateChanged(true)
        }
    }

    private val endTimeObserver: (NSNotification?) -> Unit = { _ ->
        logger.info(TAG, "endTimeObserver fired - track playback ended")
        ensureAudioSessionActive()
        NSOperationQueue.mainQueue().addOperationWithBlock {
            val nextTrackPlayed = playNextTrack()
            logger.info(TAG, "endTimeObserver playNextTrack result: $nextTrackPlayed")

            if (!nextTrackPlayed) {
                listener?.onAudioCompleted()

                player.pause()
                player.seekToTime(CMTimeMake(value = 0, timescale = 1000))

                currentTrack?.let { updateNowPlayingInfo(it) }
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
    private fun startTimeObserver() {
        // Interval set to 0.5s to balance responsiveness and overhead
        val interval = CMTimeMakeWithSeconds(0.5, NSEC_PER_SEC.toInt())
        
        timeObserver = player.addPeriodicTimeObserverForInterval(interval, queue = null, usingBlock = observer)

        if (notificationObserver != null) {
            NSNotificationCenter.defaultCenter().removeObserver(notificationObserver!!)
            notificationObserver = null
        }

        player.currentItem?.let { currentItem ->
            notificationObserver = NSNotificationCenter.defaultCenter().addObserverForName(
                name = AVPlayerItemDidPlayToEndTimeNotification,
                `object` = currentItem,
                queue = NSOperationQueue.mainQueue(),
                usingBlock = endTimeObserver
            )
            
            // Error log entries
            NSNotificationCenter.defaultCenter().addObserverForName(
                name = AVPlayerItemNewErrorLogEntryNotification,
                `object` = currentItem,
                queue = NSOperationQueue.mainQueue()
            ) { notification ->
                logger.debug(TAG, "New error log entry detected")
            }

            // Playback stalled
            NSNotificationCenter.defaultCenter().addObserverForName(
                name = AVPlayerItemPlaybackStalledNotification,
                `object` = currentItem,
                queue = NSOperationQueue.mainQueue()
            ) { notification ->
                logger.warn(TAG, "AVPlayerItemPlaybackStalledNotification - playback stalled!")
            }

            // Failed to play to end time
            NSNotificationCenter.defaultCenter().addObserverForName(
                name = AVPlayerItemFailedToPlayToEndTimeNotification,
                `object` = currentItem,
                queue = NSOperationQueue.mainQueue()
            ) { notification ->
                val error = notification?.userInfo?.get("AVPlayerItemFailedToPlayToEndTimeErrorKey") as? NSError
                if (error != null) {
                    logger.error(TAG, "AVPlayerItemFailedToPlayToEndTimeNotification received: ${error.localizedDescription} (${error.domain}:${error.code})")
                } else {
                    logger.error(TAG, "AVPlayerItemFailedToPlayToEndTimeNotification received")
                }
            }

            // Access log entries (for network debugging)
            NSNotificationCenter.defaultCenter().addObserverForName(
                name = AVPlayerItemNewAccessLogEntryNotification,
                `object` = currentItem,
                queue = NSOperationQueue.mainQueue()
            ) { _ ->
                logger.debug(TAG, "New access log entry detected")
            }
            
            // Check for immediate failure
            if (currentItem.status == AVPlayerItemStatusFailed) {
                currentItem.error?.let { error ->
                    val detailedError = buildString {
                        append("Playback failed: ${error.localizedDescription}")
                        error.localizedFailureReason?.let { reason ->
                            append(" Reason: $reason")
                        }
                        error.localizedRecoverySuggestion?.let { suggestion ->
                            append(" Suggestion: $suggestion")
                        }
                        append(" (${error.domain}:${error.code})")
                    }

                    logger.error(TAG, "AVPlayerItem FAILED with error: ${error.localizedDescription}")

                    listener?.onError(detailedError)
                }
            }
        } ?: run {
            listener?.onError()
        }
    }

    actual override fun start() {
        ensureAudioSessionActive()

        player.play()

        // Start position tracking and emit events
        startPositionUpdates()
        listener?.onPlaybackStateChanged(true)
        listener?.onPlaybackStarted()

        currentTrack?.let {
            updateNowPlayingInfo(it)
        }
    }

    actual override fun pause() {
        logger.info(TAG, "pause() called")

        // Stop position tracking
        stopPositionUpdates()
        player.pause()

        // Emit events
        listener?.onPlaybackStateChanged(false)
        listener?.onPlaybackPaused()

        currentTrack?.let {
            updateNowPlayingInfo(it)
        }
    }

    actual override fun seekTo(positionMillis: Long) {
        val time = CMTimeMake(value = positionMillis, timescale = 1000)
        player.seekToTime(time)
        currentTrack?.let { updateNowPlayingInfo(it) }
        // Emit seek completed event
        listener?.onSeekCompleted(positionMillis)
    }

    actual override fun getCurrentPosition(): Long? {
        val currentTime = player.currentTime()
        val seconds = CMTimeGetSeconds(currentTime)
        val milliseconds = seconds.toLong() * 1000
        
        return milliseconds
    }

    actual override fun getDuration(): Long? {
        val currentItem = player.currentItem
        currentItem?.let {
            val duration = it.duration
            val seconds = CMTimeGetSeconds(duration)
            val milliseconds = seconds.toLong() * 1000
            return milliseconds
        }
        
        return null
    }

    actual override fun isPlaying(): Boolean {
        val status = player.timeControlStatus
        return status == AVPlayerTimeControlStatusPlaying
    }

    private fun setupLifecycleObservers() {
        val notificationCenter = NSNotificationCenter.defaultCenter()

        backgroundObserver = notificationCenter.addObserverForName(
            name = UIApplicationDidEnterBackgroundNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue()
        ) { _ ->
            logger.info(TAG, "App entered background")
        }

        foregroundObserver = notificationCenter.addObserverForName(
            name = UIApplicationWillEnterForegroundNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue()
        ) { _ ->
            logger.info(TAG, "App will enter foreground")
        }
    }

    private companion object {
        const val TAG = "MediaPlayerController.iOS"
        const val FLAC_SUFFIX = "flac"
        // Modern standard MIME type for FLAC; iOS maps it to the native FLAC decoder.
        const val FLAC_MIME_TYPE = "audio/flac"
        // AVURLAssetOutOfBandMIMETypeKey is not exposed in the Kotlin/Native AVFoundation
        // bindings; its underlying NSString value equals the symbol name, so use it directly.
        const val AV_URL_ASSET_OUT_OF_BAND_MIME_TYPE_KEY = "AVURLAssetOutOfBandMIMETypeKey"
    }
}
