package fm.ksub.logging

/**
 * Severity levels for diagnostic logging, ordered from least to most severe.
 */
enum class LogLevel { DEBUG, INFO, WARN, ERROR }

/**
 * Platform-agnostic logging interface used throughout shared code.
 *
 * Kept deliberately small and free of any logging-library or platform types so that:
 *  - call sites in `commonMain` stay decoupled from the concrete logger (currently a
 *    Kermit + kermit-io binding), and
 *  - behaviour is unit-testable via a recording fake (see `RecordingAppLogger` in tests).
 *
 * The production binding writes to both the platform console (Logcat / OSLog) and a
 * rotating on-device log file via Kermit's `RollingFileLogWriter`.
 */
interface AppLogger {
    fun log(level: LogLevel, tag: String, message: String)

    fun debug(tag: String, message: String) = log(LogLevel.DEBUG, tag, message)
    fun info(tag: String, message: String) = log(LogLevel.INFO, tag, message)
    fun warn(tag: String, message: String) = log(LogLevel.WARN, tag, message)
    fun error(tag: String, message: String) = log(LogLevel.ERROR, tag, message)
}
