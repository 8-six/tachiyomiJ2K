package eu.kanade.tachiyomi.domain.migration

data class MigrationDownload(
    val sourceChapterPath: String,
    val targetChapterPath: String,
)
