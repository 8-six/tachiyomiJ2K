package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** One member of a merged work, in priority order. */
data class MergedSourceRow(
    val key: WorkKey,
    val title: String,
    val sourceName: String,
    val isInfo: Boolean,
    val hasChapterUpdates: Boolean,
)
