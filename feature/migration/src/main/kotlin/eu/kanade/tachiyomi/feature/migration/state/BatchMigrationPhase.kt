package eu.kanade.tachiyomi.feature.migration.state

enum class BatchMigrationPhase {
    LOADING,

    /** J2K's pre-migration step: sources, data boxes and how to pick a match. */
    OPTIONS,
    REVIEW,
    APPLYING,
    REPORT,
}
