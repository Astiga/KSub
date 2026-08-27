package fm.ksub.network.login

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.encodedPath
import io.ktor.http.takeFrom
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import fm.ksub.brand.BrandConfig
import fm.ksub.network.ApiConstants
import fm.ksub.network.models.subsonic.License
import fm.ksub.network.models.subsonic.PingResponseData
import fm.ksub.network.models.subsonic.SubsonicResponse
import fm.ksub.network.models.subsonic.User
import fm.ksub.network.exceptions.SubsonicException
import fm.ksub.utils.EncodingUtils

/**
 * Implementation of the LoginApi interface.
 */
class LoginApiImpl(private val brandConfig: BrandConfig) : LoginApi {

    private var storedUsername: String? = null
    private var storedPassword: String? = null


    override suspend fun ping(
        baseUrl: String,
        username: String,
        password: String,
        useBasicAuth: Boolean
    ): Result<SubsonicResponse<PingResponseData?>> {
        storedUsername = username
        storedPassword = password

        return try {
            val response = httpClient.get {
                loginEndpoint(
                    baseUrl = baseUrl,
                    path = ApiConstants.Endpoints.PING,
                    username = username,
                    password = password,
                    useBasicAuth = useBasicAuth
                )
            }.body<SubsonicResponse<PingResponseData?>>()

            // Validate response status
            if (response.subsonicResponse.status != "ok") {
                val error = response.subsonicResponse.error
                if (error != null) {
                    throw SubsonicException.fromError(error)
                } else {
                    throw SubsonicException(0, "Unknown Subsonic error: status=${response.subsonicResponse.status}")
                }
            }

            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getLicense(
        baseUrl: String,
        useBasicAuth: Boolean
    ): Result<SubsonicResponse<License?>> {
        return try {
            val username = storedUsername ?: throw IllegalStateException("Username not stored. Call ping() first.")
            val password = storedPassword ?: throw IllegalStateException("Password not stored. Call ping() first.")

            val response = httpClient.get {
                loginEndpoint(
                    baseUrl = baseUrl,
                    path = ApiConstants.Endpoints.GET_LICENSE,
                    username = username,
                    password = password,
                    useBasicAuth = useBasicAuth
                )
            }.body<SubsonicResponse<License?>>()

            // Validate response status
            if (response.subsonicResponse.status != "ok") {
                val error = response.subsonicResponse.error
                if (error != null) {
                    throw SubsonicException.fromError(error)
                } else {
                    throw SubsonicException(0, "Unknown Subsonic error: status=${response.subsonicResponse.status}")
                }
            }

            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getUser(
        baseUrl: String,
        targetUsername: String,
        useBasicAuth: Boolean
    ): Result<SubsonicResponse<User?>> {
        return try {
            val username = storedUsername ?: throw IllegalStateException("Username not stored. Call ping() first.")
            val password = storedPassword ?: throw IllegalStateException("Password not stored. Call ping() first.")
            val response = httpClient.get {
                loginEndpoint(
                    baseUrl = baseUrl,
                    path = ApiConstants.Endpoints.GET_USER,
                    username = username,
                    password = password,
                    useBasicAuth = useBasicAuth,
                    additionalParams = mapOf("username" to targetUsername)
                )
            }.body<SubsonicResponse<User?>>()

            // Validate response status
            if (response.subsonicResponse.status != "ok") {
                val error = response.subsonicResponse.error
                if (error != null) {
                    throw SubsonicException.fromError(error)
                } else {
                    throw SubsonicException(0, "Unknown Subsonic error: status=${response.subsonicResponse.status}")
                }
            }

            return Result.success(response)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    private val httpClient = HttpClient {
        expectSuccess = true
        install(HttpTimeout) {
            val timeout = 30000L
            connectTimeoutMillis = timeout
            requestTimeoutMillis = timeout
            socketTimeoutMillis = timeout
        }
        install(ContentNegotiation) {
            json(Json {
                isLenient = true
                ignoreUnknownKeys = true
                prettyPrint = true
            })
        }
    }

    private fun HttpRequestBuilder.loginEndpoint(
        baseUrl: String,
        path: String,
        username: String,
        password: String,
        useBasicAuth: Boolean = false,
        additionalParams: Map<String, String> = emptyMap()
    ) {
        // Obfuscate password with "enc:" prefix and utf8HexEncode
        val obfuscatedPassword = "enc:" + EncodingUtils.utf8HexEncode(password)

        url {
            takeFrom(baseUrl)
            encodedPath = "$path.view"

            if (useBasicAuth) {
                // Use HTTP Basic Authentication
                header(HttpHeaders.Authorization, EncodingUtils.basicAuthEncode(username, password))
                parameters.append("v", ApiConstants.API_VERSION)
                parameters.append("c", brandConfig.clientName)
            } else {
                // Use query parameters
                parameters.append("u", username)
                parameters.append("p", obfuscatedPassword)
                parameters.append("v", ApiConstants.API_VERSION)
                parameters.append("c", brandConfig.clientName)
            }

            additionalParams.forEach { (key, value) ->
                parameters.append(key, value)
            }

            parameters.append("f", "json")
        }
    }
}
