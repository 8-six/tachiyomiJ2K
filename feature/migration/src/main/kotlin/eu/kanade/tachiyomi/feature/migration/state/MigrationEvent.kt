package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode

sealed interface MigrationEvent {
    sealed interface Online : MigrationEvent

    /** The confirmation and the write of a ready plan. */
    sealed interface Apply : MigrationEvent

    data class Loaded(
        val sourceTitle: String,
        val sourceKind: MediaKind,
        val candidates: List<MigrationCandidateRow>,
    ) : MigrationEvent

    data object Missing : MigrationEvent

    data class OnlineLoaded(
        val candidates: List<MigrationCandidateRow>,
        val failedSources: Int = 0,
    ) : Online

    data object OnlineFailed : Online

    data object OnlineSearchRequested : Online

    /** "Search manually": the typed text replaces the title in the online search. */
    data object QuerySubmitted : Online

    /** The end of J2K's pre-migration step: searches the picked sources and picks the best match. */
    data object StartClicked : Online

    /** Opens the pre-migration step again, the only way to it once it is skipped. */
    data object OptionsRequested : MigrationEvent

    data class QueryChanged(
        val query: String,
    ) : MigrationEvent

    data class OptionsLoaded(
        val options: MigrationOptions,
    ) : MigrationEvent

    data class Options(
        val event: MigrationOptionsEvent,
    ) : MigrationEvent

    data object ConfirmRequested : Apply

    data object ConfirmDismissed : Apply

    data class DestinationSelected(
        val destination: WorkKey,
    ) : MigrationEvent

    data class ModeSelected(
        val mode: MigrationMode,
    ) : MigrationEvent

    data class PlanBuilt(
        val plan: MigrationPlanSummary,
    ) : MigrationEvent

    data class PlanRejected(
        val error: MigrationError,
    ) : MigrationEvent

    data object ApplyRequested : Apply

    data class Applied(
        val summary: MigrationApplySummary,
    ) : Apply

    data class ApplyFailed(
        val error: MigrationError,
    ) : Apply
}
