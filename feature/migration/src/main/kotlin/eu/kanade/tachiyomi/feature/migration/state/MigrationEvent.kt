package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode

sealed interface MigrationEvent {
    sealed interface Online : MigrationEvent

    /** The destination and the plan to it. */
    sealed interface Plan : MigrationEvent

    /** The confirmation and the write of a ready plan. */
    sealed interface Apply : MigrationEvent

    data class Loaded(
        val work: MigrationSide,
        val libraryRows: List<MigrationCandidateRow>,
    ) : MigrationEvent

    data object Missing : MigrationEvent

    data class OnlineLoaded(
        val rows: List<MigrationCandidateRow>,
        val failedSources: Int = 0,
    ) : Online

    data object OnlineFailed : Online

    /** "Search manually": the typed text replaces the title in the online search. */
    data object QuerySubmitted : Online

    /** Searches the picked sources and picks the best match. */
    data object StartClicked : Online

    data class PageOpened(
        val page: MigrationPage,
    ) : MigrationEvent

    data class QueryChanged(
        val query: String,
    ) : MigrationEvent

    data class OptionsLoaded(
        val options: MigrationOptions,
    ) : MigrationEvent

    data class Options(
        val event: MigrationOptionsEvent,
    ) : MigrationEvent

    data class DestinationSelected(
        val destination: WorkKey,
    ) : Plan

    data class PlanBuilt(
        val plan: MigrationPlanSummary,
        /** The destination as its source described it. */
        val destination: MigrationSide?,
    ) : Plan

    data class PlanRejected(
        val error: MigrationError,
    ) : Plan

    data object PlanRetried : Plan

    data class ConfirmRequested(
        val mode: MigrationMode,
    ) : Apply

    data object ConfirmDismissed : Apply

    data object ApplyRequested : Apply

    data class Applied(
        val receipt: MigrationReceipt,
    ) : Apply

    data class ApplyFailed(
        val error: MigrationError,
    ) : Apply
}
