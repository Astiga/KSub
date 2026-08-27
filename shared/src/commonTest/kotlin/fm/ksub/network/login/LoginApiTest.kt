package fm.ksub.network.login

import fm.ksub.network.login.LoginApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import fm.ksub.network.models.subsonic.License
import fm.ksub.network.models.subsonic.PingResponseData
import fm.ksub.network.models.subsonic.SubsonicResponse
import fm.ksub.network.models.subsonic.SubsonicResponseData
import fm.ksub.network.models.subsonic.User

@OptIn(ExperimentalCoroutinesApi::class)
class LoginApiTest {

    private class TestLoginApi : LoginApi {
        var pingResult: Result<SubsonicResponse<PingResponseData?>> = Result.success(
            SubsonicResponse(
                SubsonicResponseData(
                    status = "ok",
                    version = "1.0.0",
                    data = null
                )
            )
        )
        
        var getLicenseResult: Result<SubsonicResponse<License?>> = Result.success(
            SubsonicResponse(
                SubsonicResponseData(
                    status = "ok",
                    version = "1.0.0",
                    data = null
                )
            )
        )
        
        var getUserResult: Result<SubsonicResponse<User?>> = Result.success(
            SubsonicResponse(
                SubsonicResponseData(
                    status = "ok",
                    version = "1.0.0",
                    data = null
                )
            )
        )
        
        var lastUsername: String? = null
        var lastPassword: String? = null
        var lastUseBasicAuth: Boolean? = null
        var lastTargetUsername: String? = null
        
        var lastBaseUrl: String? = null

        override suspend fun ping(
            baseUrl: String,
            username: String,
            password: String,
            useBasicAuth: Boolean
        ): Result<SubsonicResponse<PingResponseData?>> {
            lastBaseUrl = baseUrl
            lastUsername = username
            lastPassword = password
            lastUseBasicAuth = useBasicAuth
            return pingResult
        }
        
        override suspend fun getLicense(
            baseUrl: String,
            useBasicAuth: Boolean
        ): Result<SubsonicResponse<License?>> {
            lastBaseUrl = baseUrl
            lastUseBasicAuth = useBasicAuth
            return getLicenseResult
        }

        override suspend fun getUser(
            baseUrl: String,
            targetUsername: String,
            useBasicAuth: Boolean
        ): Result<SubsonicResponse<User?>> {
            lastBaseUrl = baseUrl
            lastTargetUsername = targetUsername
            lastUseBasicAuth = useBasicAuth
            return getUserResult
        }
    }
    
    @Test
    fun testPingSuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        
        try {
            val api = TestLoginApi()
            val pingResponseData = PingResponseData(version = "1.2.0")
            api.pingResult = Result.success(
                SubsonicResponse(
                    SubsonicResponseData(
                        status = "ok",
                        version = "1.2.0",
                        data = pingResponseData
                    )
                )
            )
            
            val result = api.ping("https://test/", "testuser", "testpassword", false)
            
            assertTrue(result.isSuccess)
            val response = result.getOrNull()
            assertEquals("ok", response?.subsonicResponse?.status)
            assertEquals("1.2.0", response?.subsonicResponse?.version)
            assertEquals("1.2.0", response?.subsonicResponse?.data?.version)
            assertEquals("testuser", api.lastUsername)
            assertEquals("testpassword", api.lastPassword)
            assertEquals(false, api.lastUseBasicAuth)
        } finally {
            Dispatchers.resetMain()
        }
    }
    
    @Test
    fun testPingFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        
        try {
            val api = TestLoginApi()
            api.pingResult = Result.failure(Exception("Failed to ping server"))
            
            val result = api.ping("https://test/", "testuser", "testpassword", false)
            
            assertTrue(result.isFailure)
            assertEquals("Failed to ping server", result.exceptionOrNull()?.message)
            assertEquals("testuser", api.lastUsername)
            assertEquals("testpassword", api.lastPassword)
            assertEquals(false, api.lastUseBasicAuth)
        } finally {
            Dispatchers.resetMain()
        }
    }
    
    @Test
    fun testPingWithBasicAuth() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        
        try {
            val api = TestLoginApi()
            val pingResponseData = PingResponseData(version = "1.2.0")
            api.pingResult = Result.success(
                SubsonicResponse(
                    SubsonicResponseData(
                        status = "ok",
                        version = "1.2.0",
                        data = pingResponseData
                    )
                )
            )
            
            val result = api.ping("https://test/", "testuser", "testpassword", true)
            
            assertTrue(result.isSuccess)
            assertEquals("testuser", api.lastUsername)
            assertEquals("testpassword", api.lastPassword)
            assertEquals(true, api.lastUseBasicAuth)
        } finally {
            Dispatchers.resetMain()
        }
    }
    
    @Test
    fun testGetLicenseSuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        
        try {
            val api = TestLoginApi()
            val license = License(
                valid = true,
                email = "test@example.com",
                licenseExpires = "2023-12-31"
            )
            api.getLicenseResult = Result.success(
                SubsonicResponse(
                    SubsonicResponseData(
                        status = "ok",
                        version = "1.2.0",
                        data = license
                    )
                )
            )
            
            val result = api.getLicense("https://test/", false)
            
            assertTrue(result.isSuccess)
            val response = result.getOrNull()
            assertEquals("ok", response?.subsonicResponse?.status)
            assertEquals("1.2.0", response?.subsonicResponse?.version)
            assertEquals(true, response?.subsonicResponse?.data?.valid)
            assertEquals("test@example.com", response?.subsonicResponse?.data?.email)
            assertEquals("2023-12-31", response?.subsonicResponse?.data?.licenseExpires)
            assertEquals(false, api.lastUseBasicAuth)
        } finally {
            Dispatchers.resetMain()
        }
    }
    
    @Test
    fun testGetLicenseFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        
        try {
            val api = TestLoginApi()
            api.getLicenseResult = Result.failure(Exception("Failed to get license"))
            
            val result = api.getLicense("https://test/", false)
            
            assertTrue(result.isFailure)
            assertEquals("Failed to get license", result.exceptionOrNull()?.message)
            assertEquals(false, api.lastUseBasicAuth)
        } finally {
            Dispatchers.resetMain()
        }
    }
    
    @Test
    fun testGetLicenseWithBasicAuth() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        
        try {
            val api = TestLoginApi()
            val license = License(
                valid = true,
                email = "test@example.com",
                licenseExpires = "2023-12-31"
            )
            api.getLicenseResult = Result.success(
                SubsonicResponse(
                    SubsonicResponseData(
                        status = "ok",
                        version = "1.2.0",
                        data = license
                    )
                )
            )
            
            val result = api.getLicense("https://test/", true)
            
            assertTrue(result.isSuccess)
            assertEquals(true, api.lastUseBasicAuth)
        } finally {
            Dispatchers.resetMain()
        }
    }
    
    @Test
    fun testGetUserSuccess() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        
        try {
            val api = TestLoginApi()
            val user = User(
                username = "testuser",
                email = "test@example.com",
                scrobblingEnabled = true,
                adminRole = false,
                settingsRole = true,
                downloadRole = true,
                uploadRole = false,
                playlistRole = true,
                coverArtRole = false,
                commentRole = false,
                podcastRole = true,
                streamRole = true,
                jukeboxRole = false,
                shareRole = true
            )
            api.getUserResult = Result.success(
                SubsonicResponse(
                    SubsonicResponseData(
                        status = "ok",
                        version = "1.2.0",
                        data = user
                    )
                )
            )
            
            val result = api.getUser("https://test/", "testuser", false)
            
            assertTrue(result.isSuccess)
            val response = result.getOrNull()
            assertEquals("ok", response?.subsonicResponse?.status)
            assertEquals("1.2.0", response?.subsonicResponse?.version)
            assertEquals("testuser", response?.subsonicResponse?.data?.username)
            assertEquals("test@example.com", response?.subsonicResponse?.data?.email)
            assertEquals(true, response?.subsonicResponse?.data?.scrobblingEnabled)
            assertEquals(false, response?.subsonicResponse?.data?.adminRole)
            assertEquals(true, response?.subsonicResponse?.data?.settingsRole)
            assertEquals("testuser", api.lastTargetUsername)
            assertEquals(false, api.lastUseBasicAuth)
        } finally {
            Dispatchers.resetMain()
        }
    }
    
    @Test
    fun testGetUserFailure() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        
        try {
            val api = TestLoginApi()
            api.getUserResult = Result.failure(Exception("Failed to get user"))
            
            val result = api.getUser("https://test/", "testuser", false)
            
            assertTrue(result.isFailure)
            assertEquals("Failed to get user", result.exceptionOrNull()?.message)
            assertEquals("testuser", api.lastTargetUsername)
            assertEquals(false, api.lastUseBasicAuth)
        } finally {
            Dispatchers.resetMain()
        }
    }
    
    @Test
    fun testGetUserWithBasicAuth() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        
        try {
            val api = TestLoginApi()
            val user = User(
                username = "testuser",
                email = "test@example.com",
                scrobblingEnabled = true,
                adminRole = false,
                settingsRole = true,
                downloadRole = true,
                uploadRole = false,
                playlistRole = true,
                coverArtRole = false,
                commentRole = false,
                podcastRole = true,
                streamRole = true,
                jukeboxRole = false,
                shareRole = true
            )
            api.getUserResult = Result.success(
                SubsonicResponse(
                    SubsonicResponseData(
                        status = "ok",
                        version = "1.2.0",
                        data = user
                    )
                )
            )
            
            val result = api.getUser("https://test/", "testuser", true)
            
            assertTrue(result.isSuccess)
            assertEquals("testuser", api.lastTargetUsername)
            assertEquals(true, api.lastUseBasicAuth)
        } finally {
            Dispatchers.resetMain()
        }
    }
}