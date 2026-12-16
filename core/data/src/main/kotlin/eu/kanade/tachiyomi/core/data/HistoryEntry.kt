package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

data class HistoryEntry(
    val workKey: WorkKey,
    val workTitle: String,
    val kind: MediaKind,
    val chapterPath: String,
    val chapterTitle: String?,
    val sourceOrder: Long?,
    val lastRead: Long,
    val readDuration: Long,
)
