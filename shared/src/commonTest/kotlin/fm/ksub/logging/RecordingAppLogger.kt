package fm.ksub.logging

/**
 * Test double that records every log call so tests can assert on level, tag and message.
 * Also serves as the executable contract that the production Kermit binding must satisfy.
 */
class RecordingAppLogger : AppLogger {
    data class Entry(val level: LogLevel, val tag: String, val message: String)

    val entries = mutableListOf<Entry>()

    override fun log(level: LogLevel, tag: String, message: String) {
        entries.add(Entry(level, tag, message))
    }

    fun entriesAt(level: LogLevel): List<Entry> = entries.filter { it.level == level }
}
