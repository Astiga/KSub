package fm.ksub.logging

/**
 * Rate-limits high-frequency log lines so spammy, per-tick events (e.g. the 0.5s playback
 * state callback) do not bury signal in the log file.
 *
 * Each [key] is allowed at most one emission per [windowMillis]. The caller supplies the
 * current time so the gate is deterministic and fully unit-testable; production callers pass
 * a monotonic millisecond clock. Intended to be called from the player's single (main-thread)
 * callback path, so it is not internally synchronised.
 */
class LogThrottle(private val windowMillis: Long) {

    private val lastEmit = mutableMapOf<String, Long>()

    /**
     * Returns true if a line tagged [key] should be emitted at [nowMillis], recording the
     * emission time; returns false if the previous emission for [key] was within the window.
     */
    fun shouldLog(key: String, nowMillis: Long): Boolean {
        val last = lastEmit[key]
        return if (last == null || nowMillis - last >= windowMillis) {
            lastEmit[key] = nowMillis
            true
        } else {
            false
        }
    }
}
