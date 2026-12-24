package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** One member of a merged work, in priority order. */
data class MergedSourceRow(
    val key: WorkKey,
    val title: String,
    val sourceName: String,
    val isInfo: Boolean,
    val hasChapterUpdates: Boolean,
    val coverUrl: String? = null,
    val chapterCount: Int = 0,
    /** How many of its chapters the merged work shows: a member before it may have the rest. */
    val usedCount: Int = 0,
    val isInstalled: Boolean = true,
)
