package fm.ksub.brand

/**
 * Resolves and normalizes the backend base URL for the current session.
 *
 * Precedence: pinned host wins; else the persisted (user-entered) host if non-blank; else the brand
 * default; else "" (keeps a standalone KSub inert until configured). The result is normalized to carry
 * a scheme and the trailing '/' that the network layer relies on.
 */
object BaseUrlResolver {
    fun resolve(pinnedHost: String?, persistedHost: String?, defaultHost: String?): String {
        val raw = pinnedHost
            ?: persistedHost?.takeIf { it.isNotBlank() }
            ?: defaultHost
            ?: ""
        return normalize(raw)
    }

    fun normalize(host: String): String {
        val trimmed = host.trim()
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed
                         else "https://$trimmed"
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }
}
