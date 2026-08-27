package fm.ksub.login

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_credentials_empty
import fm.ksub.shared.generated.resources.error_server_host_required
import fm.ksub.shared.generated.resources.error_unknown
import fm.ksub.ui.common.UiText
import fm.ksub.ui.login.LoginState
import fm.ksub.ui.login.LoginViewModel
import fm.ksub.domain.usecases.AuthenticationUseCase
import fm.ksub.localpersistence.LocalPersistenceComponents
import fm.ksub.network.login.LoginApi
import fm.ksub.network.models.subsonic.License
import fm.ksub.network.models.subsonic.PingResponseData
import fm.ksub.network.models.subsonic.SubsonicResponse
import fm.ksub.network.models.subsonic.SubsonicResponseData
import fm.ksub.network.models.subsonic.User
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    class MockLocalPersistenceComponents : LocalPersistenceComponents {
        var savedUsername: String? = null
        var savedPassword: String? = null
        var savedHost: String? = null
        var writeUserNameAndPasswordCalled = false

        override suspend fun writeUserNameAndPassword(userName: String, password: String) {
            savedUsername = userName
            savedPassword = password
            writeUserNameAndPasswordCalled = true
        }

        override suspend fun readUserName(): String {
            return savedUsername ?: ""
        }

        override suspend fun readPassword(): String {
            return savedPassword ?: ""
        }

        override suspend fun deleteUserNameAndPassword() {
            // Logout preserves the host (only username/password cleared).
            savedUsername = null
            savedPassword = null
        }

        override suspend fun writeHost(host: String) {
            savedHost = host
        }

        override suspend fun readHost(): String {
            return savedHost ?: ""
        }
    }

    private fun createSuccessPingResponse(): Result<SubsonicResponse<PingResponseData?>> {
        val pingResponseData: PingResponseData? = PingResponseData(version = "1.0.0")
        val subsonicResponseData = SubsonicResponseData<PingResponseData?>(
            status = "ok",
            version = "1.0.0",
            data = pingResponseData
        )
        val subsonicResponse = SubsonicResponse(subsonicResponse = subsonicResponseData)
        return Result.success(subsonicResponse)
    }

    private fun createFailedPingResponse(): Result<SubsonicResponse<PingResponseData?>> {
        val error = fm.ksub.network.models.subsonic.SubsonicError(
            code = 40,
            message = "Invalid credentials"
        )
        val subsonicResponseData = SubsonicResponseData<PingResponseData?>(
            status = "failed",
            version = "1.0.0",
            error = error,
            data = null
        )
        val subsonicResponse = SubsonicResponse(subsonicResponse = subsonicResponseData)
        return Result.success(subsonicResponse)
    }

    private fun createSuccessLicenseResponse(): Result<SubsonicResponse<License?>> {
        val licenseData: License? = License(
            valid = true,
            email = "test@example.com",
            licenseExpires = "2025-01-01"
        )
        val subsonicResponseData = SubsonicResponseData<License?>(
            status = "ok",
            version = "1.0.0",
            data = licenseData
        )
        val subsonicResponse = SubsonicResponse(subsonicResponse = subsonicResponseData)
        return Result.success(subsonicResponse)
    }

    private fun createFailedLicenseResponse(): Result<SubsonicResponse<License?>> {
        val error = fm.ksub.network.models.subsonic.SubsonicError(
            code = 50,
            message = "License validation failed"
        )
        val subsonicResponseData = SubsonicResponseData<License?>(
            status = "failed",
            version = "1.0.0",
            error = error,
            data = null
        )
        val subsonicResponse = SubsonicResponse(subsonicResponse = subsonicResponseData)
        return Result.success(subsonicResponse)
    }

    private fun createMockAuthenticationUseCase(
        api: LoginApi,
        persistence: MockLocalPersistenceComponents
    ): AuthenticationUseCase {
        return object : AuthenticationUseCase {
            override suspend fun login(host: String, username: String, password: String): Result<Unit> {
                return try {
                    val pingResponse = api.ping(host, username, password).getOrThrow()
                    when (pingResponse.subsonicResponse.status) {
                        "ok" -> {
                            api.getLicense(host).getOrThrow()
                            persistence.writeUserNameAndPassword(username, password)
                            persistence.writeHost(host)
                            Result.success(Unit)
                        }
                        "40" -> Result.failure(Exception("This password or email is incorrect"))
                        else -> Result.failure(Exception("Invalid username or password"))
                    }
                } catch (e: Exception) {
                    Result.failure(Exception("An error occurred: ${e.message}"))
                }
            }

            override suspend fun logout(): Result<Unit> {
                return try {
                    persistence.deleteUserNameAndPassword()
                    Result.success(Unit)
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }

            override suspend fun isLoggedIn(): Boolean {
                val username = persistence.readUserName()
                val password = persistence.readPassword()
                return username.isNotBlank() && password.isNotBlank()
            }

            override suspend fun initialHost(): String = persistence.readHost()

            override val isHostFieldVisible: Boolean = true
        }
    }

    /**
     * A use case that fails login in one of two ways: by returning a failed [Result] (the
     * `onFailure` path) or by throwing (the `CoroutineExceptionHandler` path). Both reach
     * `LoginState.Error`, and both must redact.
     */
    private fun failingAuthenticationUseCase(
        error: Throwable,
        byThrowing: Boolean = false
    ): AuthenticationUseCase = object : AuthenticationUseCase {
        override suspend fun login(host: String, username: String, password: String): Result<Unit> =
            if (byThrowing) throw error else Result.failure(error)

        override suspend fun logout(): Result<Unit> = Result.success(Unit)
        override suspend fun isLoggedIn(): Boolean = false
        override suspend fun initialHost(): String = ""
        override val isHostFieldVisible: Boolean = true
    }

    /**
     * The shape Ktor produces for a 401 from `LoginApi.ping`: the full request URL, including
     * `p=enc:<hex>` — the user's plaintext password in hexadecimal.
     */
    private val credentialedKtorMessage =
        "Client request(GET http://host/rest/ping.view" +
            "?u=dan&p=enc:6d79736563726574&v=1.16.1&c=KSub&f=json) invalid: 401 Unauthorized"

    private val passwordHex = "6d79736563726574"

    @Test
    fun testFailedLoginDoesNotRenderCredentialsFromTheRequestUrl() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val viewModel = LoginViewModel(
                failingAuthenticationUseCase(Exception(credentialedKtorMessage))
            )

            viewModel.login("https://test/", "dan", "mysecret")
            advanceUntilIdle()

            val errorState = viewModel.loginState.value as LoginState.Error
            val shown = (errorState.message as UiText.Raw).value
            assertFalse(
                shown.contains(passwordHex),
                "A 401 must not print the user's password into the on-screen error banner"
            )
            assertTrue(shown.contains("p=REDACTED"), "The password parameter should be redacted, not dropped")
            assertTrue(shown.contains("401 Unauthorized"), "The diagnostic part of the message must survive")
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testAThrownFailureDoesNotRenderCredentialsFromTheRequestUrl() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            // Reaches LoginState.Error via the CoroutineExceptionHandler rather than onFailure.
            val viewModel = LoginViewModel(
                failingAuthenticationUseCase(Exception(credentialedKtorMessage), byThrowing = true)
            )

            viewModel.login("https://test/", "dan", "mysecret")
            advanceUntilIdle()

            val errorState = viewModel.loginState.value as LoginState.Error
            val shown = (errorState.message as UiText.Raw).value
            assertFalse(
                shown.contains(passwordHex),
                "The uncaught-exception path must redact too, or it becomes the way the leak survives"
            )
            assertTrue(shown.contains("p=REDACTED"), "The password parameter should be redacted, not dropped")
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testAFailureWithNoMessageStillFallsBackToTheUnknownErrorString() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val viewModel = LoginViewModel(failingAuthenticationUseCase(Exception()))

            viewModel.login("https://test/", "dan", "mysecret")
            advanceUntilIdle()

            val errorState = viewModel.loginState.value as LoginState.Error
            // Redaction must not collapse a null message to "", which would show a blank banner.
            assertEquals(UiText.Resource(Res.string.error_unknown), errorState.message)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testAThrownFailureWithNoMessageStillFallsBackToTheUnknownErrorString() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val viewModel = LoginViewModel(
                failingAuthenticationUseCase(Exception(), byThrowing = true)
            )

            viewModel.login("https://test/", "dan", "mysecret")
            advanceUntilIdle()

            val errorState = viewModel.loginState.value as LoginState.Error
            assertEquals(UiText.Resource(Res.string.error_unknown), errorState.message)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testLoginWithEmptyCredentials() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val mockApi = object : LoginApi {
                override suspend fun ping(
                    baseUrl: String,
                    username: String,
                    password: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<PingResponseData?>> {
                    throw IllegalStateException("This should not be called")
                }

                override suspend fun getLicense(
                    baseUrl: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<License?>> {
                    throw IllegalStateException("This should not be called")
                }

                override suspend fun getUser(
                    baseUrl: String,
                    targetUsername: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<User?>> {
                    throw IllegalStateException("This should not be called")
                }
            }

            val mockLocalPersistenceComponents = MockLocalPersistenceComponents()
            val authenticationUseCase = createMockAuthenticationUseCase(mockApi, mockLocalPersistenceComponents)
            val viewModel = LoginViewModel(authenticationUseCase)

            assertTrue(viewModel.loginState.value is LoginState.Initial)

            viewModel.login("https://test/", "", "")

            assertTrue(viewModel.loginState.value is LoginState.Error)
            val errorState = viewModel.loginState.value as LoginState.Error
            assertEquals(UiText.Resource(Res.string.error_credentials_empty), errorState.message)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testSuccessfulLogin() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val mockApi = object : LoginApi {
                override suspend fun ping(
                    baseUrl: String,
                    username: String,
                    password: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<PingResponseData?>> {
                    return createSuccessPingResponse()
                }

                override suspend fun getLicense(
                    baseUrl: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<License?>> {
                    return createSuccessLicenseResponse()
                }

                override suspend fun getUser(
                    baseUrl: String,
                    targetUsername: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<User?>> {
                    throw IllegalStateException("This should not be called")
                }
            }

            val mockLocalPersistenceComponents = MockLocalPersistenceComponents()
            val authenticationUseCase = createMockAuthenticationUseCase(mockApi, mockLocalPersistenceComponents)
            val viewModel = LoginViewModel(authenticationUseCase)

            assertTrue(viewModel.loginState.value is LoginState.Initial)

            viewModel.login("https://test/", "testuser", "testpassword")

            assertTrue(viewModel.loginState.value is LoginState.Loading)

            advanceUntilIdle()

            assertTrue(viewModel.loginState.value is LoginState.Success)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testFailedPing() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val mockApi = object : LoginApi {
                override suspend fun ping(
                    baseUrl: String,
                    username: String,
                    password: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<PingResponseData?>> {
                    return createFailedPingResponse()
                }

                override suspend fun getLicense(
                    baseUrl: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<License?>> {
                    throw IllegalStateException("This should not be called")
                }

                override suspend fun getUser(
                    baseUrl: String,
                    targetUsername: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<User?>> {
                    throw IllegalStateException("This should not be called")
                }
            }

            val mockLocalPersistenceComponents = MockLocalPersistenceComponents()
            val authenticationUseCase = createMockAuthenticationUseCase(mockApi, mockLocalPersistenceComponents)
            val viewModel = LoginViewModel(authenticationUseCase)

            assertTrue(viewModel.loginState.value is LoginState.Initial)

            viewModel.login("https://test/", "testuser", "testpassword")

            assertTrue(viewModel.loginState.value is LoginState.Loading)

            advanceUntilIdle()

            assertTrue(viewModel.loginState.value is LoginState.Error)
            val errorState = viewModel.loginState.value as LoginState.Error
            assertTrue((errorState.message as UiText.Raw).value.contains("Invalid username or password"))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testFailedLicenseValidation() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val mockApi = object : LoginApi {
                override suspend fun ping(
                    baseUrl: String,
                    username: String,
                    password: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<PingResponseData?>> {
                    val pingResponseData: PingResponseData? = PingResponseData(version = "1.0.0")
                    val subsonicResponseData = SubsonicResponseData<PingResponseData?>(
                        status = "ok",
                        version = "1.0.0",
                        data = pingResponseData
                    )
                    val subsonicResponse = SubsonicResponse(subsonicResponse = subsonicResponseData)
                    return Result.success(subsonicResponse)
                }

                override suspend fun getLicense(
                    baseUrl: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<License?>> {
                    return Result.failure(Exception("License validation failed"))
                }

                override suspend fun getUser(
                    baseUrl: String,
                    targetUsername: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<User?>> {
                    throw IllegalStateException("This should not be called")
                }
            }

            val mockLocalPersistenceComponents = MockLocalPersistenceComponents()
            val authenticationUseCase = createMockAuthenticationUseCase(mockApi, mockLocalPersistenceComponents)
            val viewModel = LoginViewModel(authenticationUseCase)

            assertTrue(viewModel.loginState.value is LoginState.Initial)

            viewModel.login("https://test/", "testuser", "testpassword")

            assertTrue(viewModel.loginState.value is LoginState.Loading)

            advanceUntilIdle()

            assertTrue(viewModel.loginState.value is LoginState.Error)
            val errorState = viewModel.loginState.value as LoginState.Error
            assertTrue((errorState.message as UiText.Raw).value.contains("License validation failed"))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testExceptionDuringApiCall() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val mockApi = object : LoginApi {
                override suspend fun ping(
                    baseUrl: String,
                    username: String,
                    password: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<PingResponseData?>> {
                    throw Exception("Network error")
                }

                override suspend fun getLicense(
                    baseUrl: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<License?>> {
                    throw IllegalStateException("This should not be called")
                }

                override suspend fun getUser(
                    baseUrl: String,
                    targetUsername: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<User?>> {
                    throw IllegalStateException("This should not be called")
                }
            }

            val mockLocalPersistenceComponents = MockLocalPersistenceComponents()
            val authenticationUseCase = createMockAuthenticationUseCase(mockApi, mockLocalPersistenceComponents)
            val viewModel = LoginViewModel(authenticationUseCase)

            assertTrue(viewModel.loginState.value is LoginState.Initial)

            viewModel.login("https://test/", "testuser", "testpassword")

            assertTrue(viewModel.loginState.value is LoginState.Loading)

            advanceUntilIdle()

            assertTrue(viewModel.loginState.value is LoginState.Error)
            val errorState = viewModel.loginState.value as LoginState.Error
            assertTrue((errorState.message as UiText.Raw).value.contains("An error occurred"))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testResetState() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val mockApi = object : LoginApi {
                override suspend fun ping(
                    baseUrl: String,
                    username: String,
                    password: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<PingResponseData?>> {
                    return createSuccessPingResponse()
                }

                override suspend fun getLicense(
                    baseUrl: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<License?>> {
                    return createSuccessLicenseResponse()
                }

                override suspend fun getUser(
                    baseUrl: String,
                    targetUsername: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<User?>> {
                    throw IllegalStateException("This should not be called")
                }
            }

            val mockLocalPersistenceComponents = MockLocalPersistenceComponents()
            val authenticationUseCase = createMockAuthenticationUseCase(mockApi, mockLocalPersistenceComponents)
            val viewModel = LoginViewModel(authenticationUseCase)

            assertTrue(viewModel.loginState.value is LoginState.Initial)

            viewModel.login("https://test/", "testuser", "testpassword")

            assertTrue(viewModel.loginState.value is LoginState.Loading)

            advanceUntilIdle()

            assertTrue(viewModel.loginState.value is LoginState.Success)

            viewModel.resetState()

            assertTrue(viewModel.loginState.value is LoginState.Initial)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testLocalPersistenceOnSuccessfulLogin() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val mockApi = object : LoginApi {
                override suspend fun ping(
                    baseUrl: String,
                    username: String,
                    password: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<PingResponseData?>> {
                    return createSuccessPingResponse()
                }

                override suspend fun getLicense(
                    baseUrl: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<License?>> {
                    return createSuccessLicenseResponse()
                }

                override suspend fun getUser(
                    baseUrl: String,
                    targetUsername: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<User?>> {
                    throw IllegalStateException("This should not be called")
                }
            }

            val mockLocalPersistenceComponents = MockLocalPersistenceComponents()
            val authenticationUseCase = createMockAuthenticationUseCase(mockApi, mockLocalPersistenceComponents)
            val viewModel = LoginViewModel(authenticationUseCase)

            assertTrue(!mockLocalPersistenceComponents.writeUserNameAndPasswordCalled)

            val testUsername = "testuser"
            val testPassword = "testpassword"
            viewModel.login("https://test/", testUsername, testPassword)

            advanceUntilIdle()

            assertTrue(viewModel.loginState.value is LoginState.Success)

            assertTrue(mockLocalPersistenceComponents.writeUserNameAndPasswordCalled)

            assertEquals(testUsername, mockLocalPersistenceComponents.savedUsername)
            assertEquals(testPassword, mockLocalPersistenceComponents.savedPassword)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testBlankHostBlocksSignInWhenFieldVisible() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val mockApi = object : LoginApi {
                override suspend fun ping(
                    baseUrl: String,
                    username: String,
                    password: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<PingResponseData?>> {
                    return createSuccessPingResponse()
                }

                override suspend fun getLicense(
                    baseUrl: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<License?>> {
                    return createSuccessLicenseResponse()
                }

                override suspend fun getUser(
                    baseUrl: String,
                    targetUsername: String,
                    useBasicAuth: Boolean
                ): Result<SubsonicResponse<User?>> {
                    throw IllegalStateException("This should not be called")
                }
            }

            val mockLocalPersistenceComponents = MockLocalPersistenceComponents()
            val authenticationUseCase = createMockAuthenticationUseCase(mockApi, mockLocalPersistenceComponents)
            val viewModel = LoginViewModel(authenticationUseCase)

            // Field is shown (mock isHostFieldVisible = true); a blank host must block sign-in.
            viewModel.login("", "testuser", "testpassword")

            advanceUntilIdle()

            assertTrue(viewModel.loginState.value is LoginState.Error)
            val errorState = viewModel.loginState.value as LoginState.Error
            assertEquals(UiText.Resource(Res.string.error_server_host_required), errorState.message)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
