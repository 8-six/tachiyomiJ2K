package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/** One stored work as the migration compares it with another. */
data class MigrationWorkSummary(
    val key: WorkKey,
    val title: String,
    val author: String?,
    val kind: MediaKind,
    val chapterCount: Int,
    /** The saved name when the source is not installed, or null when none is known. */
    val sourceName: String?,
    val sourceLanguage: String = "",
    val coverUrl: String? = null,
    /** When its latest chapter came out, in epoch milliseconds, or 0. */
    val lastChapterDate: Long = 0,
    val readCount: Int = 0,
)
