package fm.ksub.brand

import kotlin.test.Test
import kotlin.test.assertEquals

class BaseUrlResolverTest {

    @Test
    fun pinnedHostWins() {
        assertEquals(
            "https://pinned/",
            BaseUrlResolver.resolve("https://pinned/", "https://persisted/", "https://default/")
        )
    }

    @Test
    fun persistedHostUsedWhenNotPinned() {
        assertEquals(
            "https://persisted/",
            BaseUrlResolver.resolve(null, "https://persisted/", "https://default/")
        )
    }

    @Test
    fun defaultHostUsedWhenPersistedBlank() {
        assertEquals(
            "https://default/",
            BaseUrlResolver.resolve(null, "", "https://default/")
        )
    }

    @Test
    fun blankWhenAllNullOrEmpty() {
        assertEquals("", BaseUrlResolver.resolve(null, null, null))
    }

    @Test
    fun resolveNormalizesTheChosenHost() {
        // No scheme, no trailing slash on the entered host.
        assertEquals("https://my.server/", BaseUrlResolver.resolve(null, "my.server", null))
    }

    @Test
    fun normalizeAddsHttpsSchemeAndTrailingSlash() {
        assertEquals("https://host/", BaseUrlResolver.normalize("host"))
    }

    @Test
    fun normalizePreservesHttpScheme() {
        assertEquals("http://host/", BaseUrlResolver.normalize("http://host"))
    }

    @Test
    fun normalizeKeepsExistingTrailingSlash() {
        assertEquals("https://host/", BaseUrlResolver.normalize("https://host/"))
    }

    @Test
    fun normalizeBlankStaysBlank() {
        assertEquals("", BaseUrlResolver.normalize("   "))
    }
}
