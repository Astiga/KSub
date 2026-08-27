package fm.ksub.network.login

import fm.ksub.network.models.subsonic.License
import fm.ksub.network.models.subsonic.PingResponseData
import fm.ksub.network.models.subsonic.SubsonicResponse
import fm.ksub.network.models.subsonic.User

/**
 * Interface for the login/auth API.
 * Provides methods for authentication and license validation.
 */
interface LoginApi {
    /**
     * Ping the server to check connectivity and authentication.
     *
     * @param username The username/email (URL encoded)
     * @param password The password (will be encrypted with "enc:" prefix and utf8HexEncode)
     * @param useBasicAuth Whether to use HTTP Basic Authentication instead of query parameters
     * @return Result containing PingSuccess on success, or an Exception on failure
     */
    suspend fun ping(
        baseUrl: String,
        username: String,
        password: String,
        useBasicAuth: Boolean = false
    ): Result<SubsonicResponse<PingResponseData?>>

    /**
     * Validate the user license.
     * Uses the credentials stored from the last call to ping().
     *
     * @param useBasicAuth Whether to use HTTP Basic Authentication instead of query parameters
     * @return Result containing LicenseSuccess on success, or an Exception on failure
     */
    suspend fun getLicense(
        baseUrl: String,
        useBasicAuth: Boolean = false
    ): Result<SubsonicResponse<License?>>

    /**
     * Get user information.
     * Uses the credentials stored from the last call to ping().
     *
     * @param targetUsername The username to get information for (usually the same as the stored username)
     * @param useBasicAuth Whether to use HTTP Basic Authentication instead of query parameters
     * @return Result containing UserSuccess on success, or an Exception on failure
     */
    suspend fun getUser(
        baseUrl: String,
        targetUsername: String,
        useBasicAuth: Boolean = false
    ): Result<SubsonicResponse<User?>>
}
