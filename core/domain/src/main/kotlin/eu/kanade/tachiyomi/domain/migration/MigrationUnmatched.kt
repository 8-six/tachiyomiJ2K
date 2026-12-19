package eu.kanade.tachiyomi.domain.migration

data class MigrationUnmatched(
    val sourceChapters: List<String>,
    val history: List<MigrationReadHistory>,
    val downloads: List<String>,
    val sourceChapterTitles: List<String> = emptyList(),
)
