package eu.kanade.tachiyomi.feature.migration.state

/** Where one work of the batch stands, as J2K's `MigrationStatus` plus Tachi's skipped and missing rows. */
enum class BatchMigrationStatus {
    WAITING,
    SEARCHING,
    FOUND,
    NOT_FOUND,
    SKIPPED,
    MISSING,
    ;

    val isPending: Boolean
        get() = this == WAITING || this == SEARCHING
}
