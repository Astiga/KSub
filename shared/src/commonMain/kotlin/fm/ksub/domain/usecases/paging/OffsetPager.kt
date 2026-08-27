package fm.ksub.domain.usecases.paging

import fm.ksub.domain.usecases.EntityListCache

class OffsetPager<T>(
    private val pageSize: Int,
    seed: EntityListCache.Prefix<T>? = null,
    /**
     * Optional stable identity used to drop duplicate items. Some sources (e.g. empty-query
     * search3 artists, whose ids are name-derived) return the same entity twice within a page
     * or repeated across a page boundary; those duplicates must be removed so downstream list
     * keys stay unique. Null means no dedup (the default for sources with unique ids).
     */
    private val identity: ((T) -> Any)? = null,
    private val fetchPage: suspend (offset: Int, limit: Int) -> Result<List<T>>
) {
    var accumulated: List<T> = (seed?.items ?: emptyList()).dedup(); private set
    var isComplete: Boolean = seed?.isComplete ?: false; private set
    // The server offset tracks how many rows we've consumed, independent of any duplicates
    // we dropped, so paging stays aligned with the server's window.
    private var offset = seed?.items?.size ?: 0
    val hasMore: Boolean get() = !isComplete

    fun satisfies(count: Int) = isComplete || accumulated.size >= count

    suspend fun loadNext(): Result<List<T>>? {
        if (!hasMore) return null
        return fetchPage(offset, pageSize).onSuccess { page ->
            accumulated = (accumulated + page).dedup()
            offset += page.size
            isComplete = page.size < pageSize
        }
    }

    private fun List<T>.dedup(): List<T> {
        val id = identity ?: return this
        return distinctBy(id)
    }
}
