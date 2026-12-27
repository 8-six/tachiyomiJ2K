package eu.kanade.tachiyomi.feature.migration.state

/** A detail of the work that the user wrote over the source's, which a migration carries. */
enum class MigrationEditedField {
    TITLE,
    AUTHOR,
    ARTIST,
    DESCRIPTION,
    GENRES,
    STATUS,
    COVER,
}
