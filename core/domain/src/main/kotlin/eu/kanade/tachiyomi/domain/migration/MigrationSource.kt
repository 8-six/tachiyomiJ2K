package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.Work

data class MigrationSource(
    val work: Work,
    val author: String? = null,
    val dateAdded: Long = 0,
    val chapters: List<Chapter>,
    val categories: List<String> = emptyList(),
    val history: List<MigrationReadHistory> = emptyList(),
    val tracking: List<MigrationTracking> = emptyList(),
    val downloadedChapterPaths: Set<String> = emptySet(),
    val customInfo: MigrationCustomInfo? = null,
    val hasCustomCover: Boolean = false,
)
