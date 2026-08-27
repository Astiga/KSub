package fm.ksub.logging

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Protects the acceptance criterion "the spammy per-tick onPlaybackStateChanged log is
 * throttled / debug-level", independent of MediaPlayerController/PlayerViewModel internals.
 *
 * Models the intended call-site pattern: each periodic tick consults the throttle before
 * emitting a DEBUG line, so a flood of 0.5s ticks collapses to one line per window.
 */
class ThrottledLoggingTest {

    private fun logPlaybackStateTick(
        logger: AppLogger,
        throttle: LogThrottle,
        nowMillis: Long,
        isPlaying: Boolean,
    ) {
        if (throttle.shouldLog("playbackState", nowMillis)) {
            logger.debug("PlayerViewModel", "onPlaybackStateChanged isPlaying=$isPlaying")
        }
    }

    @Test
    fun `half-second ticks over four seconds collapse to one debug line per two-second window`() {
        val logger = RecordingAppLogger()
        val throttle = LogThrottle(windowMillis = 2_000L)

        // 9 ticks at t = 0, 500, 1000, ... 4000 ms
        var now = 0L
        repeat(9) {
            logPlaybackStateTick(logger, throttle, now, isPlaying = true)
            now += 500L
        }

        // Emissions expected at t=0, t=2000, t=4000 -> 3 lines, all DEBUG.
        val debugEntries = logger.entriesAt(LogLevel.DEBUG)
        assertEquals(3, debugEntries.size)
        assertEquals(0, logger.entriesAt(LogLevel.INFO).size)
    }

    @Test
    fun `non-throttled error lines are never suppressed`() {
        val logger = RecordingAppLogger()
        val throttle = LogThrottle(windowMillis = 2_000L)

        // Errors bypass the throttle entirely.
        logger.error("MediaPlayerController.iOS", "*** PLAYBACK ERROR *** a")
        logger.error("MediaPlayerController.iOS", "*** PLAYBACK ERROR *** b")
        // Interleaved throttled debug ticks at the same instant.
        logPlaybackStateTick(logger, throttle, nowMillis = 0L, isPlaying = false)
        logPlaybackStateTick(logger, throttle, nowMillis = 100L, isPlaying = false)

        assertEquals(2, logger.entriesAt(LogLevel.ERROR).size)
        assertEquals(1, logger.entriesAt(LogLevel.DEBUG).size)
    }
}
