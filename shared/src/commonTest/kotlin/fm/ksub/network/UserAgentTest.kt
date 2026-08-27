package fm.ksub.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UserAgentTest {

    @Test
    fun generateUserAgent_usesGivenClientNameExactlyOnce() {
        val agent = generateUserAgent("TestClient")
        assertTrue(agent.startsWith("TestClient ("))
        assertEquals(1, Regex("TestClient").findAll(agent).count())
    }
}
