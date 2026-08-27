package fm.ksub.network

import fm.ksub.brand.FakeBrandConfig
import fm.ksub.localpersistence.LocalPersistenceComponents
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BaseUrlProviderTest {

    private class FakePersistence(private val host: String) : LocalPersistenceComponents {
        override suspend fun writeUserNameAndPassword(userName: String, password: String) {}
        override suspend fun readUserName(): String = ""
        override suspend fun readPassword(): String = ""
        override suspend fun deleteUserNameAndPassword() {}
        override suspend fun writeHost(host: String) {}
        override suspend fun readHost(): String = host
    }

    @Test
    fun derivesFromPersistedHostWhenNotPinned() = runTest {
        val provider = BaseUrlProvider(
            FakeBrandConfig(subsonicHost = null, defaultSubsonicHost = "https://default/"),
            FakePersistence("https://persisted/")
        )
        assertEquals("https://persisted/", provider.baseUrl())
    }

    @Test
    fun fallsBackToDefaultWhenPersistedBlank() = runTest {
        val provider = BaseUrlProvider(
            FakeBrandConfig(subsonicHost = null, defaultSubsonicHost = "https://default/"),
            FakePersistence("")
        )
        assertEquals("https://default/", provider.baseUrl())
    }

    @Test
    fun returnsPinnedHostRegardlessOfPersisted() = runTest {
        val provider = BaseUrlProvider(
            FakeBrandConfig(subsonicHost = "https://pinned/", defaultSubsonicHost = "https://default/"),
            FakePersistence("https://persisted/")
        )
        assertEquals("https://pinned/", provider.baseUrl())
    }
}
