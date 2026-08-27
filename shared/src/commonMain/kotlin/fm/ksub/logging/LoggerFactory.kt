package fm.ksub.logging

import co.touchlab.kermit.Logger
import co.touchlab.kermit.io.RollingFileLogWriter
import co.touchlab.kermit.io.RollingFileLogWriterConfig
import co.touchlab.kermit.loggerConfigInit
import co.touchlab.kermit.platformLogWriter
import kotlinx.io.files.Path

/**
 * Builds the production [AppLogger]: writes to the platform console (Logcat / OSLog via
 * [platformLogWriter]) AND a rotating, timestamped on-device log file via kermit-io's
 * [RollingFileLogWriter]. Rotation, old-file deletion and timestamps are handled by Kermit.
 *
 * @param logDir sandbox directory for log files, resolved per platform by `logDirectory()`.
 */
fun createAppLogger(logDir: Path, clientName: String): AppLogger {
    val rollingFileWriter = RollingFileLogWriter(
        RollingFileLogWriterConfig(
            logFileName = LOG_FILE_NAME,
            logFilePath = logDir,
            rollOnSize = ROLL_ON_SIZE_BYTES,
            maxLogFiles = MAX_LOG_FILES,
            // prependTimestamp defaults to true — gives us per-line timestamps for free.
        )
    )

    val kermit = Logger(
        config = loggerConfigInit(platformLogWriter(), rollingFileWriter),
        tag = clientName,
    )

    return KermitAppLogger(kermit)
}

internal const val LOG_FILE_NAME = "ksub"
private const val ROLL_ON_SIZE_BYTES = 1L * 1024 * 1024 // ~1 MB per file
private const val MAX_LOG_FILES = 4
