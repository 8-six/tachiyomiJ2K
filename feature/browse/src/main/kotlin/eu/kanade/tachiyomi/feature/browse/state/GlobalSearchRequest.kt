package eu.kanade.tachiyomi.feature.browse.state

/**
 * What every source is asked: a query, and the filters of a remembered search, which are matched strictly on
 * [filtersSourceId], the source they were saved on, and loosely on the others, as J2K's `stageFilters` does.
 */
data class GlobalSearchRequest(
    val query: String = "",
    val filters: List<SavedFilter> = emptyList(),
    val filtersSourceId: Long? = null,
) {
    /** J2K runs no search for an empty query without filters. */
    val isEmpty: Boolean
        get() = query.isBlank() && filters.isEmpty()
}
