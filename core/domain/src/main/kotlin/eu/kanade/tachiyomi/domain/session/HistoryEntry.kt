package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.WorkKey

data class HistoryEntry(
    val workKey: WorkKey,
    val chapterPath: String,
    val lastReadAt: Long,
    val readDurationMillis: Long,
)
