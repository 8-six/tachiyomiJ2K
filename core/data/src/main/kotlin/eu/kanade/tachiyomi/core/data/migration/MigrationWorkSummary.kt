package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/** One library work as the batch list shows it before its match is known. */
data class MigrationWorkSummary(
    val key: WorkKey,
    val title: String,
    val author: String?,
    val kind: MediaKind,
    val chapterCount: Int,
    val sourceName: String?,
)
