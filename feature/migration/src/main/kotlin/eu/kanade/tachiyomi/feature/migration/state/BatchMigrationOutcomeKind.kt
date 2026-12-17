package eu.kanade.tachiyomi.feature.migration.state

enum class BatchMigrationOutcomeKind {
    MIGRATED,
    COPIED,
    SKIPPED,
    NOT_FOUND,
    FAILED,
}
