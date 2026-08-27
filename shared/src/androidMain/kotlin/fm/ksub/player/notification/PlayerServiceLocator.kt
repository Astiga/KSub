package fm.ksub.player.notification

import android.annotation.SuppressLint
import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.session.MediaSession

/**
 * Service locator to manage ExoPlayer, MediaSession, and notification components
 */
@SuppressLint("UnsafeOptInUsageError")
object PlayerServiceLocator {
    private lateinit var appContext: Context

    fun init(context: Context) {
        if (!::appContext.isInitialized) {
            appContext = context
        }
    }

    val audioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
    }


    val exoPlayer: Player by lazy {
        ExoPlayer.Builder(appContext)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setTrackSelector(DefaultTrackSelector(appContext))
            .build()
    }

    val mediaSession: MediaSession by lazy {
        MediaSession.Builder(appContext, exoPlayer).build()
    }

    val musicNotificationManager: MusicNotificationManager by lazy {
        MusicNotificationManager(appContext, exoPlayer)
    }
}
