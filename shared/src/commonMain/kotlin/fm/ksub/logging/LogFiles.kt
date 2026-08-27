package fm.ksub.logging

import kotlinx.io.files.SystemFileSystem

// All current + rolled log files, for export.
fun allLogFilePaths(): List<String> {
    val dir = logDirectory()
    return SystemFileSystem.list(dir)
        .filter { it.name.startsWith(LOG_FILE_NAME) }
        .map { it.toString() }
        .sorted()
}
