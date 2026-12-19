package eu.kanade.tachiyomi.core.data.migration

enum class MigrationBatchFailure {
    MISSING,
    REJECTED,
    APPLY_FAILED,
}
