package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode

sealed interface MigrationEvent {
    sealed interface Online : MigrationEvent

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

    data object ApplyRequested : MigrationEvent

    data class Applied(
        val summary: MigrationApplySummary,
    ) : MigrationEvent

    data class ApplyFailed(
        val error: MigrationError,
    ) : MigrationEvent
}
