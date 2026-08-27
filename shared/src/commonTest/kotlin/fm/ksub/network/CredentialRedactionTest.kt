package fm.ksub.network

import kotlin.test.Test
import kotlin.test.assertEquals

class CredentialRedactionTest {

    @Test
    fun testRedactsPasswordInTheMiddleOfAQueryString() {
        val message = "Client request(GET http://host/rest/getMusicFolders.view" +
            "?u=dan&p=enc:6d79736563726574&v=1.16.1&c=KSub&f=json) invalid: 401 Unauthorized"

        assertEquals(
            "Client request(GET http://host/rest/getMusicFolders.view" +
                "?u=dan&p=REDACTED&v=1.16.1&c=KSub&f=json) invalid: 401 Unauthorized",
            message.redactCredentials()
        )
    }

    @Test
    fun testRedactsPasswordAtTheEndOfAQueryString() {
        assertEquals(
            "http://host/rest/ping.view?u=dan&p=REDACTED",
            "http://host/rest/ping.view?u=dan&p=enc:6d79736563726574".redactCredentials()
        )
    }

    @Test
    fun testRedactsTokenAndSalt() {
        assertEquals(
            "http://host/rest/ping.view?u=dan&t=REDACTED&s=REDACTED&v=1.16.1",
            "http://host/rest/ping.view?u=dan&t=26719a1196d2a940&s=c19b2d&v=1.16.1".redactCredentials()
        )
    }

    @Test
    fun testKeepsUsernameAndDiagnosticParameters() {
        val message = "http://host/rest/ping.view?u=dan&v=1.16.1&c=KSub&f=json"
        assertEquals(message, message.redactCredentials())
    }

    @Test
    fun testLeavesAMessageWithNoUrlUnchanged() {
        val message = "Directory not found"
        assertEquals(message, message.redactCredentials())
    }

    @Test
    fun testSafeMessageRedactsTheRequestUrlInAKtorExceptionMessage() {
        val exception = Exception(
            "Client request(GET http://host/rest/getMusicFolders.view" +
                "?u=dan&p=enc:6d79736563726574&v=1.16.1&c=KSub&f=json) invalid: 401 Unauthorized"
        )

        assertEquals(
            "Client request(GET http://host/rest/getMusicFolders.view" +
                "?u=dan&p=REDACTED&v=1.16.1&c=KSub&f=json) invalid: 401 Unauthorized",
            exception.safeMessage()
        )
    }

    @Test
    fun testSafeMessageOfAnExceptionWithNoMessageIsEmpty() {
        assertEquals("", Exception().safeMessage())
    }
}