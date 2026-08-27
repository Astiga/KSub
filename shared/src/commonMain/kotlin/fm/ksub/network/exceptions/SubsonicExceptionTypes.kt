package fm.ksub.network.exceptions

// Generic/Miscellaneous errors (0, 10, 60, 70)
class GenericSubsonicException(message: String) : SubsonicException(0, message)
class RequiredParameterMissingException(message: String) : SubsonicException(10, message)
class TrialPeriodExpiredException(message: String) : SubsonicException(60, message)
class RequestedDataNotFoundException(message: String) : SubsonicException(70, message)

// Protocol version errors (20, 30)
class IncompatibleClientProtocolException(message: String) : ProtocolVersionException(20, message)
class IncompatibleServerProtocolException(message: String) : ProtocolVersionException(30, message)

// Authentication errors (40-44)
class WrongUsernameOrPasswordException(message: String) : AuthenticationException(40, message)
class TokenAuthenticationNotSupportedException(message: String) : AuthenticationException(41, message)
class AuthenticationMechanismNotSupportedException(message: String) : AuthenticationException(42, message)
class MultipleAuthenticationMechanismsException(message: String) : AuthenticationException(43, message)
class InvalidApiKeyException(message: String) : AuthenticationException(44, message)

// Authorization errors (50)
class UserNotAuthorizedException(message: String) : AuthorizationException(50, message)

// Unknown error codes
class UnknownSubsonicException(errorCode: Int, message: String) : SubsonicException(errorCode, message)
