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
    val options: MigrationOptions = MigrationOptions(),
    val query: String = "",
    val isChoosingOptions: Boolean = false,
    val isConfirming: Boolean = false,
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
                query = event.sourceTitle,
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

        is MigrationEvent.Apply -> {
            reduceApply(event)
        }

        is MigrationEvent.QueryChanged -> {
            copy(query = event.query)
        }

        is MigrationEvent.OptionsLoaded -> {
            copy(options = event.options, isChoosingOptions = !event.options.values.isPreMigrationSkipped)
        }

        MigrationEvent.OptionsRequested -> {
            copy(isChoosingOptions = !isApplying)
        }

        is MigrationEvent.Options -> {
            reduceOptions(event.event)
        }
    }

private fun MigrationUiState.reduceApply(event: MigrationEvent.Apply): MigrationUiState =
    when (event) {
        MigrationEvent.ConfirmRequested -> {
            copy(isConfirming = plan != null && !isPlanning && !isApplying)
        }

        MigrationEvent.ConfirmDismissed -> {
            copy(isConfirming = false)
        }

        MigrationEvent.ApplyRequested -> {
            if (plan == null || isPlanning || isApplying) {
                copy(isConfirming = false)
            } else {
                copy(isApplying = true, isConfirming = false, error = null)
            }
        }

        is MigrationEvent.Applied -> {
            copy(isApplying = false, plan = null, result = event.summary, error = null)
        }

        is MigrationEvent.ApplyFailed -> {
            copy(isApplying = false, error = event.error)
        }
    }

private fun MigrationUiState.reduceOptions(event: MigrationOptionsEvent): MigrationUiState {
    val next = copy(options = options.reduce(event))
    val isReplanned = event is MigrationOptionsEvent.FlagToggled && selectedDestination != null

    return if (isReplanned) next.copy(isPlanning = true, plan = null, result = null, error = null) else next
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

        MigrationEvent.StartClicked -> {
            if (options.isStartAvailable) {
                copy(
                    isChoosingOptions = false,
                    selectedDestination = null,
                    plan = null,
                    isPlanning = false,
                    error = null,
                ).searchingOnline()
            } else {
                this
            }
        }

        MigrationEvent.OnlineSearchRequested,
        MigrationEvent.QuerySubmitted,
        -> {
            searchingOnline()
        }
    }

private fun MigrationUiState.searchingOnline(): MigrationUiState =
    copy(
        onlineCandidates = emptyList(),
        isSearchingOnline = true,
        hasOnlineSearchFailed = false,
        onlineFailedSources = 0,
    )
