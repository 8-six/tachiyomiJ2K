package eu.kanade.tachiyomi.core.data.migration

/** What happened to one work of a batch migration. */
sealed interface MigrationBatchOutcome {
    data class Migrated(
        val report: MigrationApplyReport,
    ) : MigrationBatchOutcome

    /** The user skipped it, or no destination was found. */
    data object Skipped : MigrationBatchOutcome

    data class Failed(
        val reason: MigrationBatchFailure,
    ) : MigrationBatchOutcome
}
