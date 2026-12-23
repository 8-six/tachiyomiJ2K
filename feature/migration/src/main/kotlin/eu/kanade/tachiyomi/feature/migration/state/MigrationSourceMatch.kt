package eu.kanade.tachiyomi.feature.migration.state

/** J2K's pre-migration menu: picks several sources at once. */
enum class MigrationSourceMatch {
    NONE,
    ALL,

    /** The sources Browse does not hide. */
    ENABLED,
    PINNED,
}
