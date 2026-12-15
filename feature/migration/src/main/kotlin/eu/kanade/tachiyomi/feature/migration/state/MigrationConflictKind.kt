package eu.kanade.tachiyomi.feature.migration.state

enum class MigrationConflictKind {
    DUPLICATE_DESTINATION_NUMBER,
    DUPLICATE_DESTINATION_TITLE,
    DUPLICATE_SOURCE_NUMBER,
    EXISTING_CHAPTER_STATE,
    EXISTING_HISTORY,
}
