package fm.ksub.network.models.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a Subsonic API error response.
 *
 * Error codes:
 * - 0: Generic error
 * - 10: Required parameter is missing
 * - 20: Incompatible client REST protocol version
 * - 30: Incompatible server REST protocol version
 * - 40: Wrong username or password
 * - 41: Token authentication not supported for LDAP users
 * - 42: Provided authentication mechanism not supported
 * - 43: Multiple conflicting authentication mechanisms provided
 * - 44: Invalid API key
 * - 50: User not authorized for operation
 * - 60: Trial period expired (requires Subsonic Premium upgrade)
 * - 70: Requested data not found
 */
@Serializable
data class SubsonicError(
    @SerialName("code")
    val code: Int,

    @SerialName("message")
    val message: String
)
