package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.ReadingPosition

data class MigrationChapterWrite(
    val path: String,
    val title: String,
    val sourceOrder: Long,
    val position: ReadingPosition,
    val isRead: Boolean,
    val isBookmarked: Boolean,
    /** The chapters of the source work that this one stands for. */
    val sourcePaths: List<String> = emptyList(),
)
