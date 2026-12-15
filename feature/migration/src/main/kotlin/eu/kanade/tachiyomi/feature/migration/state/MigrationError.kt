package eu.kanade.tachiyomi.feature.migration.state

enum class MigrationError {
    FORMAT_MISMATCH,
    SAME_WORK,
    ENTRY_MISSING,
    DESTINATION_FETCH_FAILED,
    APPLY_FAILED,
}
