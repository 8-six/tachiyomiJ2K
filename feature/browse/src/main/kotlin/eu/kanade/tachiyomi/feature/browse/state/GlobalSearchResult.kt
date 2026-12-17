package eu.kanade.tachiyomi.feature.browse.state

/** One source's answer; [filterResult] is null when the search carries no filters. */
data class GlobalSearchResult(
    val sourceId: Long,
    val outcome: GlobalSearchOutcome,
    val filterResult: FilterApplyResult? = null,
)
