package fm.ksub.network.exceptions

import fm.ksub.network.models.subsonic.SubsonicError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SubsonicExceptionTest {

    @Test
    fun `fromError creates GenericSubsonicException for code 0`() {
        val error = SubsonicError(code = 0, message = "Generic error")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is GenericSubsonicException)
        assertEquals(0, exception.errorCode)
        assertEquals("Subsonic error 0: Generic error", exception.message)
    }

    @Test
    fun `fromError creates WrongUsernameOrPasswordException for code 40`() {
        val error = SubsonicError(code = 40, message = "Wrong username or password")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is WrongUsernameOrPasswordException)
        assertTrue(exception is AuthenticationException)
        assertEquals(40, exception.errorCode)
    }

    @Test
    fun `fromError creates UserNotAuthorizedException for code 50`() {
        val error = SubsonicError(code = 50, message = "User not authorized")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is UserNotAuthorizedException)
        assertTrue(exception is AuthorizationException)
        assertEquals(50, exception.errorCode)
    }

    @Test
    fun `fromError creates IncompatibleClientProtocolException for code 20`() {
        val error = SubsonicError(code = 20, message = "Incompatible client protocol")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is IncompatibleClientProtocolException)
        assertTrue(exception is ProtocolVersionException)
        assertEquals(20, exception.errorCode)
    }

    @Test
    fun `fromError creates UnknownSubsonicException for unknown code`() {
        val error = SubsonicError(code = 999, message = "Unknown error")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is UnknownSubsonicException)
        assertEquals(999, exception.errorCode)
    }

    @Test
    fun `all authentication exceptions extend AuthenticationException`() {
        val codes = listOf(40, 41, 42, 43, 44)
        codes.forEach { code ->
            val error = SubsonicError(code = code, message = "Auth error")
            val exception = SubsonicException.fromError(error)
            assertTrue(exception is AuthenticationException, "Code $code should create AuthenticationException")
        }
    }

    @Test
    fun `fromError creates RequiredParameterMissingException for code 10`() {
        val error = SubsonicError(code = 10, message = "Required parameter is missing")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is RequiredParameterMissingException)
        assertEquals(10, exception.errorCode)
    }

    @Test
    fun `fromError creates IncompatibleServerProtocolException for code 30`() {
        val error = SubsonicError(code = 30, message = "Incompatible server protocol")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is IncompatibleServerProtocolException)
        assertTrue(exception is ProtocolVersionException)
        assertEquals(30, exception.errorCode)
    }

    @Test
    fun `fromError creates TrialPeriodExpiredException for code 60`() {
        val error = SubsonicError(code = 60, message = "Trial period expired")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is TrialPeriodExpiredException)
        assertEquals(60, exception.errorCode)
    }

    @Test
    fun `fromError creates RequestedDataNotFoundException for code 70`() {
        val error = SubsonicError(code = 70, message = "Requested data not found")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is RequestedDataNotFoundException)
        assertEquals(70, exception.errorCode)
    }

    @Test
    fun `fromError creates TokenAuthenticationNotSupportedException for code 41`() {
        val error = SubsonicError(code = 41, message = "Token auth not supported")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is TokenAuthenticationNotSupportedException)
        assertTrue(exception is AuthenticationException)
        assertEquals(41, exception.errorCode)
    }

    @Test
    fun `fromError creates AuthenticationMechanismNotSupportedException for code 42`() {
        val error = SubsonicError(code = 42, message = "Auth mechanism not supported")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is AuthenticationMechanismNotSupportedException)
        assertTrue(exception is AuthenticationException)
        assertEquals(42, exception.errorCode)
    }

    @Test
    fun `fromError creates MultipleAuthenticationMechanismsException for code 43`() {
        val error = SubsonicError(code = 43, message = "Multiple auth mechanisms")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is MultipleAuthenticationMechanismsException)
        assertTrue(exception is AuthenticationException)
        assertEquals(43, exception.errorCode)
    }

    @Test
    fun `fromError creates InvalidApiKeyException for code 44`() {
        val error = SubsonicError(code = 44, message = "Invalid API key")
        val exception = SubsonicException.fromError(error)

        assertTrue(exception is InvalidApiKeyException)
        assertTrue(exception is AuthenticationException)
        assertEquals(44, exception.errorCode)
    }

    @Test
    fun `all protocol exceptions extend ProtocolVersionException`() {
        val codes = listOf(20, 30)
        codes.forEach { code ->
            val error = SubsonicError(code = code, message = "Protocol error")
            val exception = SubsonicException.fromError(error)
            assertTrue(exception is ProtocolVersionException, "Code $code should create ProtocolVersionException")
        }
    }

    @Test
    fun `exception messages preserve server message`() {
        val serverMessage = "Custom server error message"
        val error = SubsonicError(code = 40, message = serverMessage)
        val exception = SubsonicException.fromError(error)

        assertTrue(exception.message?.contains(serverMessage) == true, "Exception message should contain server message")
    }
}
