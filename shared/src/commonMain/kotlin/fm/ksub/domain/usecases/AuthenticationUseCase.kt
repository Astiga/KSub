package fm.ksub.domain.usecases

interface AuthenticationUseCase {
    suspend fun login(host: String, username: String, password: String): Result<Unit>
    suspend fun logout(): Result<Unit>
    suspend fun isLoggedIn(): Boolean
    /** Host to pre-fill the login field: persisted host, else brand default, else "". */
    suspend fun initialHost(): String
    /** True when the host field should be shown (brand not pinned). */
    val isHostFieldVisible: Boolean
}