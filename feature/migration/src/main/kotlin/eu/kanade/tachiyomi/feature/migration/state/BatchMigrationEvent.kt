package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode

sealed interface BatchMigrationEvent {
    /** Events the ViewModel sends itself as the searches and the apply run. */
    sealed interface Internal : BatchMigrationEvent

    /** Events of the "Search manually" sheet. */
    sealed interface Manual : BatchMigrationEvent

    data class Options(
        val event: MigrationOptionsEvent,
    ) : BatchMigrationEvent

    data object StartClicked : BatchMigrationEvent

    /** Opens the options again over the list, the only way to them once they are skipped. */
    data object OptionsRequested : BatchMigrationEvent

    data object OptionsClosed : BatchMigrationEvent

    data class SkipClicked(
        val key: WorkKey,
    ) : BatchMigrationEvent

    data class MigrateNowClicked(
        val key: WorkKey,
        val mode: MigrationMode,
    ) : BatchMigrationEvent

    data class ApplyAllClicked(
        val mode: MigrationMode,
    ) : BatchMigrationEvent

    data object ConfirmDismissed : BatchMigrationEvent

    data object ApplyConfirmed : BatchMigrationEvent

    data object StopRequested : BatchMigrationEvent

    data object StopDismissed : BatchMigrationEvent

    data class ManualSearchOpened(
        val key: WorkKey,
    ) : Manual

    data class ManualQueryChanged(
        val query: String,
    ) : Manual

    data object ManualQuerySubmitted : Manual

    data class ManualCandidatePicked(
        val candidate: WorkKey,
    ) : Manual

    data object ManualSearchDismissed : Manual

    data class ManualResults(
        val results: List<MigrationCandidateRow>,
        val hasFailed: Boolean,
    ) : Manual

    data object ManualPrepareFailed : Manual

    data class Loaded(
        val options: MigrationOptions,
        val items: List<BatchMigrationItem>,
    ) : Internal

    data class ItemSearching(
        val key: WorkKey,
    ) : Internal

    data class ItemMatched(
        val key: WorkKey,
        val status: BatchMigrationStatus,
        val destination: MigrationCandidateRow? = null,
    ) : Internal

    data class ItemRemoved(
        val key: WorkKey,
    ) : Internal

    data class ApplyProgress(
        val done: Int,
        val total: Int,
    ) : Internal

    data class Finished(
        val report: BatchMigrationReportSummary,
    ) : Internal
}
