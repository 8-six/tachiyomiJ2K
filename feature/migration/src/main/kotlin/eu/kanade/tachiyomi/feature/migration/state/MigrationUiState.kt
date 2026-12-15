package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode

@Immutable
data class MigrationUiState(
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val sourceTitle: String = "",
    val sourceKind: MediaKind = MediaKind.MANGA,
    val candidates: List<MigrationCandidateRow> = emptyList(),
    val onlineCandidates: List<MigrationCandidateRow> = emptyList(),
    val isSearchingOnline: Boolean = false,
    val hasOnlineSearchFailed: Boolean = false,
    val onlineFailedSources: Int = 0,
    val selectedDestination: WorkKey? = null,
    val mode: MigrationMode = MigrationMode.MOVE,
    val isPlanning: Boolean = false,
    val plan: MigrationPlanSummary? = null,
    val isApplying: Boolean = false,
    val result: MigrationApplySummary? = null,
    val error: MigrationError? = null,
)

fun MigrationUiState.reduce(event: MigrationEvent): MigrationUiState =
    when (event) {
        is MigrationEvent.Loaded -> {
            copy(
                isLoading = false,
                isMissing = false,
                sourceTitle = event.sourceTitle,
                sourceKind = event.sourceKind,
                candidates = event.candidates,
            )
        }

        MigrationEvent.Missing -> {
            MigrationUiState(isLoading = false, isMissing = true)
        }

        is MigrationEvent.Online -> {
            reduceOnline(event)
        }

        is MigrationEvent.DestinationSelected -> {
            copy(
                selectedDestination = event.destination,
                isPlanning = true,
                plan = null,
                result = null,
                error = null,
            )
        }

        is MigrationEvent.ModeSelected -> {
            copy(
                mode = event.mode,
                isPlanning = selectedDestination != null,
                plan = null,
                result = null,
                error = null,
            )
        }

        is MigrationEvent.PlanBuilt -> {
            copy(isPlanning = false, plan = event.plan, error = null)
        }

        is MigrationEvent.PlanRejected -> {
            copy(isPlanning = false, plan = null, error = event.error)
        }

        MigrationEvent.ApplyRequested -> {
            if (plan == null || isPlanning || isApplying) this else copy(isApplying = true, error = null)
        }

        is MigrationEvent.Applied -> {
            copy(isApplying = false, plan = null, result = event.summary, error = null)
        }

        is MigrationEvent.ApplyFailed -> {
            copy(isApplying = false, error = event.error)
        }
    }

private fun MigrationUiState.reduceOnline(event: MigrationEvent.Online): MigrationUiState =
    when (event) {
        is MigrationEvent.OnlineLoaded -> {
            copy(
                onlineCandidates = event.candidates,
                isSearchingOnline = false,
                hasOnlineSearchFailed = false,
                onlineFailedSources = event.failedSources,
            )
        }

        MigrationEvent.OnlineFailed -> {
            copy(
                onlineCandidates = emptyList(),
                isSearchingOnline = false,
                hasOnlineSearchFailed = true,
                onlineFailedSources = 0,
            )
        }

        MigrationEvent.OnlineSearchRequested -> {
            copy(
                onlineCandidates = emptyList(),
                isSearchingOnline = true,
                hasOnlineSearchFailed = false,
                onlineFailedSources = 0,
            )
        }
    }
