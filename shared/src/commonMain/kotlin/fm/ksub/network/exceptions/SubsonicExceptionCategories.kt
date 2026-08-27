package fm.ksub.network.exceptions

/**
 * Base class for authentication-related errors (40-44).
 */
open class AuthenticationException(
    errorCode: Int,
    message: String
) : SubsonicException(errorCode, message)

/**
 * Base class for authorization errors (50).
 */
open class AuthorizationException(
    errorCode: Int,
    message: String
) : SubsonicException(errorCode, message)

/**
 * Base class for protocol version compatibility errors (20, 30).
 */
open class ProtocolVersionException(
    errorCode: Int,
    message: String
) : SubsonicException(errorCode, message)
