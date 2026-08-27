package fm.ksub.logging

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import co.touchlab.kermit.Logger as Kermit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The production binding is the last line of defence for the exported log file.
 *
 * Call sites are expected to redact before they log — but the log file is attached to support
 * email, so it must be structurally incapable of carrying a credential even when a call site
 * forgets. These tests pin that guarantee against the real [KermitAppLogger], not a stand-in.
 */
class KermitAppLoggerTest {

    private class RecordingLogWriter : LogWriter() {
        data class Written(val severity: Severity, val tag: String, val message: String)

        val written = mutableListOf<Written>()

        override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
            written.add(Written(severity, tag, message))
        }
    }

    private fun loggerWithWriter(writer: RecordingLogWriter): AppLogger =
        KermitAppLogger(Kermit(config = loggerConfigInit(writer), tag = "KSub"))

    private val credentialedMessage =
        "Client request(GET http://host/rest/stream.view" +
            "?u=dan&p=enc:6d79736563726574&v=1.16.1&c=KSub&f=json) invalid: 401 Unauthorized"

    @Test
    fun testACredentialedMessageIsRedactedBeforeItReachesKermit() {
        val writer = RecordingLogWriter()

        loggerWithWriter(writer).error("BaseApi", credentialedMessage)

        val reached = writer.written.single().message
        assertFalse(
            reached.contains("6d79736563726574"),
            "The binding must not hand the password to Kermit — it ends up in the exported log file"
        )
        assertTrue(reached.contains("p=REDACTED"), "The password parameter should be redacted, not dropped")
        assertTrue(reached.contains("401 Unauthorized"), "The diagnostic part of the message must survive")
        assertTrue(reached.contains("u=dan"), "The username is not a credential and support needs it")
    }

    @Test
    fun testEveryLevelIsRedacted() {
        val writer = RecordingLogWriter()
        val logger = loggerWithWriter(writer)

        logger.debug("Tag", credentialedMessage)
        logger.info("Tag", credentialedMessage)
        logger.warn("Tag", credentialedMessage)
        logger.error("Tag", credentialedMessage)

        assertEquals(4, writer.written.size, "All four levels should have reached the writer")
        writer.written.forEach { entry ->
            assertFalse(
                entry.message.contains("6d79736563726574"),
                "${entry.severity} bypassed redaction"
            )
        }
    }

    @Test
    fun testAMessageWithNoCredentialsIsPassedThroughUnchanged() {
        val writer = RecordingLogWriter()

        loggerWithWriter(writer).info("BrowserNavigationUseCase", "Loaded 12 music folders")

        assertEquals("Loaded 12 music folders", writer.written.single().message)
    }

    @Test
    fun testLevelAndTagAreStillMappedCorrectly() {
        val writer = RecordingLogWriter()
        val logger = loggerWithWriter(writer)

        logger.debug("D", "d")
        logger.info("I", "i")
        logger.warn("W", "w")
        logger.error("E", "e")

        assertEquals(
            listOf(
                Severity.Debug to "D",
                Severity.Info to "I",
                Severity.Warn to "W",
                Severity.Error to "E"
            ),
            writer.written.map { it.severity to it.tag }
        )
    }
}
