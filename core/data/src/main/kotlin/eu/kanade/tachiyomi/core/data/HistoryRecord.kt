package eu.kanade.tachiyomi.core.data

data class HistoryRecord(
    val chapterPath: String,
    val lastRead: Long,
    val readDuration: Long,
)
