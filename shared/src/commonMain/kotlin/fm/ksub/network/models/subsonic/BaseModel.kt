package fm.ksub.network.models.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Interface for all Subsonic API response data.
 * Contains common fields that appear in every Subsonic response.
 * All response data classes must implement this interface.
 */
interface SubsonicResponseDataBase {
    val status: String
    val version: String
    val serverVersion: String?
    val error: SubsonicError?
}

@Serializable
data class SubsonicResponse<T>(
    @SerialName("subsonic-response")
    val subsonicResponse: SubsonicResponseData<T>
)

@Serializable
data class SubsonicResponseData<T>(
    @SerialName("status")
    override val status: String,

    @SerialName("version")
    override val version: String,

    @SerialName("serverVersion")
    override val serverVersion: String? = null,

    @SerialName("error")
    override val error: SubsonicError? = null,

    val data: T? = null,
) : SubsonicResponseDataBase