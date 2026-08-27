package fm.ksub.network.exceptions

import fm.ksub.network.models.subsonic.SubsonicError

/**
 * Base exception for all Subsonic API errors.
 * Contains the original error code and message from the server.
 */
open class SubsonicException(
    val errorCode: Int,
    message: String,
    cause: Throwable? = null
) : Exception("Subsonic error $errorCode: $message", cause) {

    companion object {
        /**
         * Factory method to create the appropriate exception type based on error code.
         */
        fun fromError(error: SubsonicError): SubsonicException {
            return when (error.code) {
                0 -> GenericSubsonicException(error.message)
                10 -> RequiredParameterMissingException(error.message)
                20 -> IncompatibleClientProtocolException(error.message)
                30 -> IncompatibleServerProtocolException(error.message)
                40 -> WrongUsernameOrPasswordException(error.message)
                41 -> TokenAuthenticationNotSupportedException(error.message)
                42 -> AuthenticationMechanismNotSupportedException(error.message)
                43 -> MultipleAuthenticationMechanismsException(error.message)
                44 -> InvalidApiKeyException(error.message)
                50 -> UserNotAuthorizedException(error.message)
                60 -> TrialPeriodExpiredException(error.message)
                70 -> RequestedDataNotFoundException(error.message)
                else -> UnknownSubsonicException(error.code, error.message)
            }
        }
    }
}
