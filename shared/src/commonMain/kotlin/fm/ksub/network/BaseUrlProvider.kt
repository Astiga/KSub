package fm.ksub.network

import fm.ksub.brand.BaseUrlResolver
import fm.ksub.brand.BrandConfig
import fm.ksub.localpersistence.LocalPersistenceComponents

/**
 * Derives the backend base URL on demand from the bound brand + the persisted host. Stateless
 * replacement for the former ApiConstants.BASE_URL global — nothing to push at startup, and
 * session restore falls out for free. Post-login network calls read this; the login calls receive the
 * resolved URL as a parameter (the entered host isn't persisted until sign-in succeeds).
 */
class BaseUrlProvider(
    private val brandConfig: BrandConfig,
    private val localPersistenceComponents: LocalPersistenceComponents
) {
    suspend fun baseUrl(): String = BaseUrlResolver.resolve(
        pinnedHost = brandConfig.subsonicHost,
        persistedHost = localPersistenceComponents.readHost(),
        defaultHost = brandConfig.defaultSubsonicHost
    )
}
