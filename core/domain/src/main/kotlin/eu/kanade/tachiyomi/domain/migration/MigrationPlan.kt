package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.Work

data class MigrationPlan(
    val source: Work,
    val destination: Work,
    val destinationAuthor: String?,
    val destinationDateAdded: Long,
    val mode: MigrationMode,
    val chapters: List<MigrationChapterWrite>,
    val history: List<MigrationReadHistory>,
    val categories: List<String>,
    val tracking: List<MigrationTracking>,
    val downloads: List<MigrationDownload>,
    val unmatched: MigrationUnmatched,
    val conflicts: List<MigrationConflict>,
    val customInfo: MigrationCustomInfo? = null,
    val hasCustomCover: Boolean = false,
) {
    init {
        require(source.kind == destination.kind) {
            "source kind ${source.kind} must match destination kind ${destination.kind}"
        }

        require(source.key != destination.key) {
            "source and destination must differ, both are ${source.key}"
        }
    }
}
