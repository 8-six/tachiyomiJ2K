package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** One member of a merged work, in priority order. */
data class MergedSourceRow(
    val key: WorkKey,
    val title: String,
    val sourceName: String,
    val isInfo: Boolean,
    val hasChapterUpdates: Boolean,
    /** How many of its chapters the merged work shows: a member before it may have the rest. */
    val usedCount: Int = 0,
    val runs: List<MergedChapterRun> = emptyList(),
    val isInstalled: Boolean = true,
    /** Its place among the colors of the sheet, which it keeps wherever it moves. */
    val colorIndex: Int = 0,
    /** Another member has this name too, so only the title tells them apart. */
    val isNameShared: Boolean = false,
)
