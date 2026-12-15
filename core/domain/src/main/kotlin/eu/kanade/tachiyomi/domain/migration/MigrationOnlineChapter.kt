package eu.kanade.tachiyomi.domain.migration

data class MigrationOnlineChapter(
    val path: String,
    val title: String,
    val sourceOrder: Long,
)
