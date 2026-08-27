package fm.ksub.domain.usecases

import fm.ksub.ui.common.UiText

sealed class EntityListState<out T, out S> {
    data object Initial : EntityListState<Nothing, Nothing>()
    data object Loading : EntityListState<Nothing, Nothing>()
    data class Success<T, S>(
        val entities: List<T>,
        val sortType: S? = null,
        val hasMore: Boolean = false,
        val isLoadingMore: Boolean = false
    ) : EntityListState<T, S>()
    data class Error(val message: UiText?) : EntityListState<Nothing, Nothing>()
}
