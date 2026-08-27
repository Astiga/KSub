package fm.ksub.network.browser

import fm.ksub.brand.BrandConfig
import fm.ksub.brand.FakeBrandConfig
import fm.ksub.localpersistence.LocalPersistenceComponents
import fm.ksub.network.BaseUrlProvider
import fm.ksub.network.exceptions.UserNotAuthorizedException
import fm.ksub.network.exceptions.WrongUsernameOrPasswordException
import fm.ksub.network.models.subsonic.*
import fm.ksub.utils.BaseApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests that verify Subsonic error responses are properly validated for ALL response types,
 * not just SubsonicResponse<T>.
 *
 * This test exposes the bug that was fixed:
 * - Before: MusicFoldersResponse and similar types had no error field and were never validated
 * - After: All response types extend SubsonicResponseDataBase and are validated in BaseApi
 */
class BrowserApiErrorHandlingTest {

    private fun testPersistence() = object : LocalPersistenceComponents {
        override suspend fun readUserName() = "test"
        override suspend fun readPassword() = "test"
        override suspend fun writeUserNameAndPassword(userName: String, password: String) {}
        override suspend fun deleteUserNameAndPassword() {}
        override suspend fun writeHost(host: String) {}
        override suspend fun readHost() = ""
    }

    // These tests only exercise response validation, so neither the provider nor the brand
    // config's clientName is ever actually read.
    private fun testBrandConfig(): BrandConfig = FakeBrandConfig()

    private fun testBaseUrlProvider() = BaseUrlProvider(testBrandConfig(), testPersistence())

    /**
     * Test that demonstrates MusicFoldersResponse WITH error is now properly validated.
     * This test would have PASSED with the bug (returning Success with empty data)
     * but now correctly FAILS and returns a typed exception.
     */
    @Test
    fun `getMusicFolders with authentication error should throw WrongUsernameOrPasswordException`() = runTest {
        // Create a mock response with Subsonic error
        val errorResponse = SubsonicResponseData<MusicFolders?>(
            status = "failed",
            version = "1.16.0",
            serverVersion = "Test Server",
            error = SubsonicError(code = 40, message = "Wrong username or password"),
            data = null
        )

        // Directly test the validation function
        val baseApi = BaseApi(testPersistence(), testBaseUrlProvider(), testBrandConfig())

        // Verify that validation throws the correct exception
        try {
            baseApi.validateSubsonicResponseData(errorResponse)
            throw AssertionError("Expected WrongUsernameOrPasswordException to be thrown")
        } catch (e: WrongUsernameOrPasswordException) {
            assertEquals(40, e.errorCode)
            assertTrue(e.message?.contains("Wrong username or password") == true)
        }
    }

    /**
     * Test that MusicFoldersResponse authorization errors are validated.
     */
    @Test
    fun `getMusicFolders with authorization error should throw UserNotAuthorizedException`() = runTest {
        val errorResponse = SubsonicResponseData<MusicFolders?>(
            status = "failed",
            version = "1.16.0",
            serverVersion = "Test Server",
            error = SubsonicError(code = 50, message = "User not authorized for this operation"),
            data = null
        )

        val baseApi = BaseApi(testPersistence(), testBaseUrlProvider(), testBrandConfig())

        try {
            baseApi.validateSubsonicResponseData(errorResponse)
            throw AssertionError("Expected UserNotAuthorizedException to be thrown")
        } catch (e: UserNotAuthorizedException) {
            assertEquals(50, e.errorCode)
            assertTrue(e.message?.contains("User not authorized") == true)
        }
    }

    /**
     * Test that MusicDirectoryResponse errors are validated.
     */
    @Test
    fun `getMusicDirectory with error should throw appropriate exception`() = runTest {
        val errorResponse = SubsonicResponseData<Directory?>(
            status = "failed",
            version = "1.16.0",
            serverVersion = "Test Server",
            error = SubsonicError(code = 70, message = "Requested data not found"),
            data = null
        )

        val baseApi = BaseApi(testPersistence(), testBaseUrlProvider(), testBrandConfig())

        try {
            baseApi.validateSubsonicResponseData(errorResponse)
            throw AssertionError("Expected RequestedDataNotFoundException to be thrown")
        } catch (e: fm.ksub.network.exceptions.RequestedDataNotFoundException) {
            assertEquals(70, e.errorCode)
            assertTrue(e.message?.contains("Requested data not found") == true)
        }
    }

    /**
     * Test that successful responses don't throw exceptions.
     */
    @Test
    fun `getMusicFolders with success response should not throw`() = runTest {
        val successResponse = SubsonicResponseData<MusicFolders?>(
            status = "ok",
            version = "1.16.0",
            serverVersion = "Test Server",
            error = null,
            data = MusicFolders(musicFolder = listOf(
                MusicFolder(id = 1, name = "Music")
            ))
        )

        val baseApi = BaseApi(testPersistence(), testBaseUrlProvider(), testBrandConfig())

        // Should not throw
        baseApi.validateSubsonicResponseData(successResponse)
    }
}
