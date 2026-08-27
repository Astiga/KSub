package fm.ksub.logging

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Pins the contract of the [AppLogger] convenience methods. The production Kermit binding
 * must map these to the equivalent Kermit severities; this fake verifies the level routing
 * that the binding has to honour.
 */
class AppLoggerTest {

    @Test
    fun `debug routes to DEBUG level with tag and message`() {
        val logger = RecordingAppLogger()
        logger.debug("MediaPlayerController.iOS", "playNextTrack() called")
        assertEquals(
            listOf(RecordingAppLogger.Entry(LogLevel.DEBUG, "MediaPlayerController.iOS", "playNextTrack() called")),
            logger.entries
        )
    }

    @Test
    fun `info warn and error route to their respective levels`() {
        val logger = RecordingAppLogger()
        logger.info("tag", "i")
        logger.warn("tag", "w")
        logger.error("tag", "e")
        assertEquals(
            listOf(
                RecordingAppLogger.Entry(LogLevel.INFO, "tag", "i"),
                RecordingAppLogger.Entry(LogLevel.WARN, "tag", "w"),
                RecordingAppLogger.Entry(LogLevel.ERROR, "tag", "e"),
            ),
            logger.entries
        )
    }

    @Test
    fun `levels are ordered from least to most severe`() {
        assertEquals(0, LogLevel.DEBUG.ordinal)
        assertEquals(3, LogLevel.ERROR.ordinal)
    }
}
