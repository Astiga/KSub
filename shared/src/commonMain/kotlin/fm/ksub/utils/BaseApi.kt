package fm.ksub.utils

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import fm.ksub.brand.BrandConfig
import fm.ksub.localpersistence.LocalPersistenceComponents
import fm.ksub.network.ApiConstants
import fm.ksub.network.BaseUrlProvider
import fm.ksub.network.models.subsonic.SubsonicResponse
import fm.ksub.network.models.subsonic.serializers.SubsonicResponseConverter
import fm.ksub.network.exceptions.SubsonicException
import fm.ksub.network.generateUserAgent
import org.koin.core.component.KoinComponent

class BaseApi(
    private val localPersistenceComponents: LocalPersistenceComponents,
    private val baseUrlProvider: BaseUrlProvider,
    @PublishedApi internal val brandConfig: BrandConfig
) : KoinComponent {

    // Public so the inline request methods below can reach it (they can only touch public members,
    // like getCredentials()). Derives the session base URL on demand — no global state.
    suspend fun currentBaseUrl(): String = baseUrlProvider.baseUrl()

    val httpClient = HttpClient {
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
        install(UserAgent) {
            agent = generateUserAgent(brandConfig.clientName)
        }
    }

    suspend fun getCredentials(): Pair<String, String> {
        val username = localPersistenceComponents.readUserName()
        val password = localPersistenceComponents.readPassword()
        return Pair(username, password)
    }

    /**
     * Validates the Subsonic response status and throws appropriate exception if failed.
     * @throws SubsonicException if status is not "ok"
     */
    fun <T> validateSubsonicResponse(response: SubsonicResponse<T>): SubsonicResponse<T> {
        validateSubsonicResponseData(response.subsonicResponse)
        return response
    }

    /**
     * Validates any SubsonicResponseDataBase and throws appropriate exception if failed.
     * @throws SubsonicException if status is not "ok"
     */
    fun validateSubsonicResponseData(responseData: fm.ksub.network.models.subsonic.SubsonicResponseDataBase) {
        if (responseData.status != "ok") {
            val error = responseData.error
            if (error != null) {
                throw SubsonicException.fromError(error)
            } else {
                // Fallback if error object is missing but status indicates failure
                throw SubsonicException(0, "Unknown Subsonic error: status=${responseData.status}")
            }
        }
    }

    suspend inline fun <reified T> makeApiRequest(
        endpoint: String,
        additionalParams: Map<String, String> = emptyMap()
    ): Result<SubsonicResponse<T>> {
        val (username, password) = getCredentials()
        val baseUrl = currentBaseUrl()
        val obfuscatedPassword = "enc:" + EncodingUtils.utf8HexEncode(password)
        return try {
            val responseBody = httpClient.get("$baseUrl/$endpoint") {
                url {
                    encodedPath = "$endpoint.view"
                    parameters.append("u", username ?: "")
                    parameters.append("p", obfuscatedPassword)
                    parameters.append("v", ApiConstants.API_VERSION)
                    parameters.append("c", brandConfig.clientName)
                    parameters.append("f", "json")
                    additionalParams.forEach { (key, value) ->
                        parameters.append(key, value)
                    }
                }
            }.body<String>()
            val response = SubsonicResponseConverter.fromJson<T>(responseBody)
            validateSubsonicResponse(response)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createStreamUrl(id: String, maxBitRate: String, endpoint: String): String {
        val (username, password) = getCredentials()
        val baseUrl = currentBaseUrl()

        val obfuscatedPassword = "enc:" + EncodingUtils.utf8HexEncode(password)

        return buildString {
            append("${baseUrl}rest/$endpoint.view?")
            append("u=$username")
            append("&p=$obfuscatedPassword")
            append("&v=${ApiConstants.API_VERSION}")
            append("&c=${brandConfig.clientName}")
            append("&id=$id")
            append("&maxBitRate=$maxBitRate")
            append("&f=json")
        }
    }

    suspend fun createArtUrl(id: String): String {
        val (username, password) = getCredentials()
        val baseUrl = currentBaseUrl()
        val obfuscatedPassword = "enc:" + EncodingUtils.utf8HexEncode(password)
        return buildString {
            append("${baseUrl}${ApiConstants.Endpoints.GET_COVER_ART}?")
            append("u=$username")
            append("&p=$obfuscatedPassword")
            append("&v=${ApiConstants.API_VERSION}")
            append("&c=${brandConfig.clientName}")
            append("&id=$id")
        }
    }
}
