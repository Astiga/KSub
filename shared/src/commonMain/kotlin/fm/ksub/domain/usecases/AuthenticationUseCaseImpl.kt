package fm.ksub.domain.usecases

import fm.ksub.brand.BaseUrlResolver
import fm.ksub.brand.BrandConfig
import fm.ksub.localpersistence.LocalPersistenceComponents
import fm.ksub.network.login.LoginApi

class AuthenticationUseCaseImpl(
    private val loginApi: LoginApi,
    private val localPersistenceComponents: LocalPersistenceComponents,
    private val brandConfig: BrandConfig
) : AuthenticationUseCase {

    override val isHostFieldVisible: Boolean
        get() = brandConfig.subsonicHost == null

    override suspend fun initialHost(): String {
        val persisted = localPersistenceComponents.readHost()
        return persisted.ifBlank { brandConfig.defaultSubsonicHost ?: "" }
    }

    override suspend fun login(host: String, username: String, password: String): Result<Unit> {
        return try {
            val baseUrl = BaseUrlResolver.resolve(brandConfig.subsonicHost, host, brandConfig.defaultSubsonicHost)
            if (baseUrl.isBlank()) {
                return Result.failure(Exception("Please enter a server host"))
            }
            loginApi.ping(baseUrl, username, password).getOrThrow()
            loginApi.getLicense(baseUrl).getOrThrow()
            localPersistenceComponents.writeUserNameAndPassword(username, password)
            localPersistenceComponents.writeHost(host)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            localPersistenceComponents.deleteUserNameAndPassword()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun isLoggedIn(): Boolean {
        val username = localPersistenceComponents.readUserName()
        val password = localPersistenceComponents.readPassword()
        return username.isNotBlank() && password.isNotBlank()
    }
}
