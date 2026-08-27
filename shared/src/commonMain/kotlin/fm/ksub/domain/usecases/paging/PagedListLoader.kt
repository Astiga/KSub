package fm.ksub.domain.usecases.paging

import fm.ksub.domain.usecases.EntityListCache
import fm.ksub.domain.usecases.EntityListState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import fm.ksub.network.safeMessage
import fm.ksub.ui.common.UiText
import org.jetbrains.compose.resources.StringResource

class PagedListLoader<T>(
    private val cache: EntityListCache<T>,
    private val errorTemplate: StringResource
) {
    private val _state = MutableStateFlow<EntityListState<T, Nothing>>(EntityListState.Initial)
    val state: StateFlow<EntityListState<T, Nothing>> = _state

    private var pager: OffsetPager<T>? = null
    private var currentKey: String? = null

    suspend fun load(
        cacheKey: String,
        pageSize: Int,
        identity: ((T) -> Any)? = null,
        fetchPage: suspend (offset: Int, limit: Int) -> Result<List<T>>
    ) {
        currentKey = cacheKey
        val p = OffsetPager(pageSize, cache.getPrefix(cacheKey), identity, fetchPage).also { pager = it }
        if (p.satisfies(pageSize)) {
            _state.value = EntityListState.Success(p.accumulated, hasMore = p.hasMore)
            return
        }
        _state.value = EntityListState.Loading
        p.loadNext()?.onSuccess { emitSuccess(cacheKey, p) }?.onFailure { fail(it) }
    }

    suspend fun loadMore() {
        val p = pager ?: return
        val key = currentKey ?: return
        val s = _state.value
        if (s !is EntityListState.Success || !s.hasMore) return
        _state.value = EntityListState.Success(p.accumulated, hasMore = true, isLoadingMore = true)
        p.loadNext()?.onSuccess { emitSuccess(key, p) }?.onFailure { fail(it) }
    }

    fun setComplete(cacheKey: String?, items: List<T>) {
        cacheKey?.let { cache.store(it, items, isComplete = true) }
        _state.value = EntityListState.Success(items, hasMore = false)
    }

    fun cachedComplete(cacheKey: String): List<T>? = cache.getComplete(cacheKey)

    private fun emitSuccess(cacheKey: String, p: OffsetPager<T>) {
        cache.store(cacheKey, p.accumulated, p.isComplete)
        _state.value = EntityListState.Success(p.accumulated, hasMore = p.hasMore)
    }

    /** Publishes an error, formatted with [errorTemplate] (used by non-paged fetch paths). */
    fun fail(t: Throwable) {
        _state.value = EntityListState.Error(UiText.Resource(errorTemplate, listOf(t.safeMessage())))
    }
}
