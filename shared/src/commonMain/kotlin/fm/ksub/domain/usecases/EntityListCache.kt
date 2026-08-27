package fm.ksub.domain.usecases

interface EntityListCache<T> {
    data class Prefix<T>(val items: List<T>, val isComplete: Boolean)

    fun store(key: String, items: List<T>, isComplete: Boolean)
    fun getPrefix(key: String): Prefix<T>?
    fun getComplete(key: String): List<T>?
    fun clearCache()
}

class EntityListCacheImpl<T> : EntityListCache<T> {
    private val cache = mutableMapOf<String, EntityListCache.Prefix<T>>()

    override fun store(key: String, items: List<T>, isComplete: Boolean) {
        val existing = cache[key]
        val longest = if (existing != null && existing.items.size >= items.size) existing.items else items
        cache[key] = EntityListCache.Prefix(longest, isComplete || existing?.isComplete == true)
    }

    override fun getPrefix(key: String) = cache[key]

    override fun getComplete(key: String) = cache[key]?.takeIf { it.isComplete }?.items

    override fun clearCache() = cache.clear()
}
