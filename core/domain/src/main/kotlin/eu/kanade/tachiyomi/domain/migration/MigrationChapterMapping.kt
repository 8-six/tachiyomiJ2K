package eu.kanade.tachiyomi.domain.migration

internal data class MigrationChapterMapping(
    val writes: List<MigrationChapterWrite>,
    val sourceToDestination: Map<String, String>,
)
