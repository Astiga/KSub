package fm.ksub.logging

import kotlinx.io.files.Path

// Sandbox directory for log files (created if absent by the actual).
expect fun logDirectory(): Path

// Share the given files via the platform share UI (UIActivityViewController / chooser).
expect fun shareLogFiles(filePaths: List<String>)
