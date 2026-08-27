package fm.ksub.logging

import co.touchlab.kermit.Logger as Kermit
import fm.ksub.network.redactCredentials

/**
 * Production [AppLogger] backed by Kermit. Kept in this single file so no Kermit type leaks
 * into call sites — the rest of the app depends only on [AppLogger].
 *
 * Maps our [LogLevel] onto Kermit's per-severity string methods. Behaviour is pinned by the
 * `RecordingAppLogger` contract used in the logging unit tests.
 *
 * Every message is run through [redactCredentials] before it reaches Kermit. The exported log
 * file is attached to support email, so this binding is the structural backstop that keeps a
 * credential out of that file even when a call site forgets to redact. Call sites are still
 * expected to redact (some text also reaches the UI, which has no such chokepoint), but the
 * backstop means a forgotten conversion can no longer reopen the log-file leak.
 */
class KermitAppLogger(private val kermit: Kermit) : AppLogger {
    override fun log(level: LogLevel, tag: String, message: String) {
        val safe = message.redactCredentials()
        when (level) {
            LogLevel.DEBUG -> kermit.d(messageString = safe, tag = tag)
            LogLevel.INFO -> kermit.i(messageString = safe, tag = tag)
            LogLevel.WARN -> kermit.w(messageString = safe, tag = tag)
            LogLevel.ERROR -> kermit.e(messageString = safe, tag = tag)
        }
    }
}
