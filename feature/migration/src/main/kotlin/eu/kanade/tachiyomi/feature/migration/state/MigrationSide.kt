package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** One of the two works the sheet compares. What is null or zero is not known, or not known yet. */
@Immutable
data class MigrationSide(
    val key: WorkKey,
    val title: String,
    val sourceName: String? = null,
    val coverUrl: String? = null,
    val chapterCount: Int? = null,
    /** When its latest chapter came out, in epoch milliseconds. */
    val lastChapterDate: Long = 0,
    val sourceLanguage: String = "",
    val readCount: Int? = null,
)
