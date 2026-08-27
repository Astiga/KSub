package fm.ksub.logging

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LogThrottleTest {

    @Test
    fun `first call for a key is allowed`() {
        val throttle = LogThrottle(windowMillis = 2_000L)
        assertTrue(throttle.shouldLog("playbackState", nowMillis = 0L))
    }

    @Test
    fun `second call within the window is suppressed`() {
        val throttle = LogThrottle(windowMillis = 2_000L)
        throttle.shouldLog("playbackState", nowMillis = 0L)
        assertFalse(throttle.shouldLog("playbackState", nowMillis = 1_999L))
    }

    @Test
    fun `call exactly at the window boundary is allowed`() {
        val throttle = LogThrottle(windowMillis = 2_000L)
        throttle.shouldLog("playbackState", nowMillis = 0L)
        assertTrue(throttle.shouldLog("playbackState", nowMillis = 2_000L))
    }

    @Test
    fun `call after the window is allowed and resets the window`() {
        val throttle = LogThrottle(windowMillis = 2_000L)
        throttle.shouldLog("playbackState", nowMillis = 0L)
        assertTrue(throttle.shouldLog("playbackState", nowMillis = 2_500L))
        // The window now restarts from 2_500.
        assertFalse(throttle.shouldLog("playbackState", nowMillis = 3_000L))
    }

    @Test
    fun `distinct keys are throttled independently`() {
        val throttle = LogThrottle(windowMillis = 2_000L)
        assertTrue(throttle.shouldLog("playbackState", nowMillis = 0L))
        assertTrue(throttle.shouldLog("position", nowMillis = 0L))
        assertFalse(throttle.shouldLog("playbackState", nowMillis = 500L))
        assertFalse(throttle.shouldLog("position", nowMillis = 500L))
    }
}
