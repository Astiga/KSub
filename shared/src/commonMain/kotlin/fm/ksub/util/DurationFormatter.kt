package fm.ksub.util

/**
 * Formats duration in seconds to human-readable string.
 * Examples: "45 min", "1h 23min", "0 min"
 */
fun formatDuration(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}min"
        hours > 0 -> "${hours}h"
        else -> "$minutes min"
    }
}
