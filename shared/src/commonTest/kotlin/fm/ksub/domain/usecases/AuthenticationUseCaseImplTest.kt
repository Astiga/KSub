package fm.ksub.domain.usecases

import fm.ksub.brand.BrandConfig
import fm.ksub.brand.FakeBrandConfig
import fm.ksub.localpersistence.LocalPersistenceComponents
import fm.ksub.network.login.LoginApi
import fm.ksub.network.models.subsonic.License
import fm.ksub.network.models.subsonic.PingResponseData
import fm.ksub.network.models.subsonic.SubsonicResponse
import fm.ksub.network.models.subsonic.SubsonicResponseData
import fm.ksub.network.models.subsonic.User
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthenticationUseCaseImplTest {

    private class MockPersistence(initialHost: String? = null) : LocalPersistenceComponents {
        var username: String? = null
        var password: String? = null
        var host: String? = initialHost

        override suspend fun writeUserNameAndPassword(userName: String, password: String) {
            this.username = userName
            this.password = password
        }
        override suspend fun readUserName(): String = username ?: ""
        override suspend fun readPassword(): String = password ?: ""
        override suspend fun deleteUserNameAndPassword() {
            // Logout preserves the host.
            username = null
            password = null
        }
        override suspend fun writeHost(host: String) { this.host = host }
        override suspend fun readHost(): String = host ?: ""
    }

    private class MockApi : LoginApi {
        var pingCalled = false
        var lastPingBaseUrl: String? = null
        var lastLicenseBaseUrl: String? = null

        override suspend fun ping(
            baseUrl: String,
            username: String,
            password: String,
            useBasicAuth: Boolean
        ): Result<SubsonicResponse<PingResponseData?>> {
            pingCalled = true
            lastPingBaseUrl = baseUrl
            return Result.success(
                SubsonicResponse(SubsonicResponseData<PingResponseData?>(status = "ok", version = "1.0.0", data = null))
            )
        }

        override suspend fun getLicense(
            baseUrl: String,
            useBasicAuth: Boolean
        ): Result<SubsonicResponse<License?>> {
            lastLicenseBaseUrl = baseUrl
            return Result.success(
                SubsonicResponse(SubsonicResponseData<License?>(status = "ok", version = "1.0.0", data = null))
            )
        }

        override suspend fun getUser(
            baseUrl: String,
            targetUsername: String,
            useBasicAuth: Boolean
        ): Result<SubsonicResponse<User?>> {
            throw IllegalStateException("This should not be called")
        }
    }

    private fun useCase(
        api: LoginApi,
        persistence: LocalPersistenceComponents,
        brand: BrandConfig
    ) = AuthenticationUseCaseImpl(api, persistence, brand)

    @Test
    fun loginPersistsEnteredHostOnSuccess() = runTest {
        val api = MockApi()
        val persistence = MockPersistence()
        val useCase = useCase(api, persistence, FakeBrandConfig(subsonicHost = null, defaultSubsonicHost = null))

        val result = useCase.login("https://server/", "user", "pass")

        assertTrue(result.isSuccess)
        assertEquals("https://server/", persistence.host)
    }

    @Test
    fun loginPassesResolvedBaseUrlToPingAndLicense() = runTest {
        val api = MockApi()
        val useCase = useCase(api, MockPersistence(), FakeBrandConfig(subsonicHost = null, defaultSubsonicHost = null))

        useCase.login("my.server", "user", "pass")

        // The entered host is normalized before it reaches the network layer.
        assertEquals("https://my.server/", api.lastPingBaseUrl)
        assertEquals("https://my.server/", api.lastLicenseBaseUrl)
    }

    @Test
    fun loginWithBlankHostIsBlockedAndDoesNotPing() = runTest {
        val api = MockApi()
        val useCase = useCase(api, MockPersistence(), FakeBrandConfig(subsonicHost = null, defaultSubsonicHost = null))

        val result = useCase.login("", "user", "pass")

        assertTrue(result.isFailure)
        assertFalse(api.pingCalled)
    }

    @Test
    fun pinnedBrandAuthenticatesAgainstPinRegardlessOfEnteredHost() = runTest {
        val api = MockApi()
        val useCase = useCase(api, MockPersistence(), FakeBrandConfig(subsonicHost = "https://pinned/", defaultSubsonicHost = null))

        useCase.login("https://ignored/", "user", "pass")

        assertEquals("https://pinned/", api.lastPingBaseUrl)
    }

    @Test
    fun initialHostReturnsPersistedHost() = runTest {
        val persistence = MockPersistence(initialHost = "https://saved/")
        val useCase = useCase(MockApi(), persistence, FakeBrandConfig(subsonicHost = null, defaultSubsonicHost = "https://default/"))

        assertEquals("https://saved/", useCase.initialHost())
    }

    @Test
    fun initialHostFallsBackToBrandDefault() = runTest {
        val useCase = useCase(MockApi(), MockPersistence(), FakeBrandConfig(subsonicHost = null, defaultSubsonicHost = "https://default/"))

        assertEquals("https://default/", useCase.initialHost())
    }

    @Test
    fun hostFieldVisibleWhenBrandNotPinned() {
        val useCase = useCase(MockApi(), MockPersistence(), FakeBrandConfig(subsonicHost = null, defaultSubsonicHost = null))
        assertTrue(useCase.isHostFieldVisible)
    }

    @Test
    fun hostFieldHiddenWhenBrandPinned() {
        val useCase = useCase(MockApi(), MockPersistence(), FakeBrandConfig(subsonicHost = "https://pinned/", defaultSubsonicHost = null))
        assertFalse(useCase.isHostFieldVisible)
    }

    @Test
    fun logoutPreservesHost() = runTest {
        val persistence = MockPersistence(initialHost = "https://saved/")
        persistence.username = "user"
        persistence.password = "pass"
        val useCase = useCase(MockApi(), persistence, FakeBrandConfig(subsonicHost = null, defaultSubsonicHost = null))

        useCase.logout()

        assertEquals("https://saved/", persistence.readHost())
    }
}
