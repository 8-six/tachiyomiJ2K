package eu.kanade.tachiyomi.domain.migration

data class MigrationReadHistory(
    val chapterPath: String,
    val lastRead: Long,
    val readDuration: Long,
)
