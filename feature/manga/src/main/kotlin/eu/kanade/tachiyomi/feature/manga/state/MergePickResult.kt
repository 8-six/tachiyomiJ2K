package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** [mergedKey] is null when none of the picked works could be merged, and [rejectedCount] is how many could not. */
data class MergePickResult(
    val mergedKey: WorkKey?,
    val rejectedCount: Int = 0,
)
