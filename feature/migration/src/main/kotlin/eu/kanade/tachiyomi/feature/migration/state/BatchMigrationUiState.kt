package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode

@Immutable
data class BatchMigrationUiState(
    val phase: BatchMigrationPhase = BatchMigrationPhase.LOADING,
    val options: MigrationOptions = MigrationOptions(),
    val items: List<BatchMigrationItem> = emptyList(),
    val manualSearch: BatchManualSearch? = null,
    val confirmingMode: MigrationMode? = null,
    val isStopConfirming: Boolean = false,
    val applied: Int = 0,
    val applyTotal: Int = 0,
    val report: BatchMigrationReportSummary? = null,
) {
    /** J2K's title count: works whose search finished. */
    val doneCount: Int
        get() = items.count { item -> !item.status.isPending }

    val isSearchFinished: Boolean
        get() = items.none { item -> item.status.isPending }

    val foundCount: Int
        get() = items.count { item -> item.status == BatchMigrationStatus.FOUND }

    val isApplyAvailable: Boolean
        get() = phase == BatchMigrationPhase.REVIEW && isSearchFinished && foundCount > 0
}

fun BatchMigrationUiState.reduce(event: BatchMigrationEvent): BatchMigrationUiState =
    when (event) {
        is BatchMigrationEvent.Internal -> reduceInternal(event)
        is BatchMigrationEvent.Manual -> reduceManual(event)
        is BatchMigrationEvent.Options -> copy(options = options.reduce(event.event))
        BatchMigrationEvent.StartClicked -> startSearch()
        is BatchMigrationEvent.SkipClicked -> withItem(event.key) { item -> skip(item) }
        is BatchMigrationEvent.MigrateNowClicked -> this
        is BatchMigrationEvent.ApplyAllClicked -> copy(confirmingMode = event.mode.takeIf { isApplyAvailable })
        BatchMigrationEvent.ConfirmDismissed -> copy(confirmingMode = null)
        BatchMigrationEvent.ApplyConfirmed -> applyConfirmed()
        BatchMigrationEvent.StopRequested -> copy(isStopConfirming = phase == BatchMigrationPhase.REVIEW)
        BatchMigrationEvent.StopDismissed -> copy(isStopConfirming = false)
    }

private fun BatchMigrationUiState.startSearch(): BatchMigrationUiState =
    if (phase == BatchMigrationPhase.OPTIONS && options.isStartAvailable) {
        copy(phase = BatchMigrationPhase.REVIEW)
    } else {
        this
    }

private fun BatchMigrationUiState.applyConfirmed(): BatchMigrationUiState =
    if (confirmingMode == null || !isApplyAvailable) {
        copy(confirmingMode = null)
    } else {
        copy(phase = BatchMigrationPhase.APPLYING, applied = 0, applyTotal = items.size)
    }

// A skipped row stays skipped; J2K's "Don't migrate" removes it from the apply, not from the report.
private fun skip(item: BatchMigrationItem): BatchMigrationItem =
    if (item.status.isPending) item else item.copy(status = BatchMigrationStatus.SKIPPED, destination = null)

private fun BatchMigrationUiState.withItem(
    key: WorkKey,
    change: (BatchMigrationItem) -> BatchMigrationItem,
): BatchMigrationUiState = copy(items = items.map { item -> if (item.key == key) change(item) else item })

private fun BatchMigrationUiState.reduceInternal(event: BatchMigrationEvent.Internal): BatchMigrationUiState =
    when (event) {
        is BatchMigrationEvent.Loaded -> {
            copy(
                phase =
                    if (event.options.values.isPreMigrationSkipped) {
                        BatchMigrationPhase.REVIEW
                    } else {
                        BatchMigrationPhase.OPTIONS
                    },
                options = event.options,
                items = event.items,
            )
        }

        is BatchMigrationEvent.ItemSearching -> {
            withItem(event.key) { item -> item.copy(status = BatchMigrationStatus.SEARCHING) }
        }

        is BatchMigrationEvent.ItemMatched -> {
            withItem(event.key) { item -> item.copy(status = event.status, destination = event.destination) }
        }

        is BatchMigrationEvent.ItemRemoved -> {
            copy(items = items.filter { item -> item.key != event.key })
        }

        is BatchMigrationEvent.ApplyProgress -> {
            copy(applied = event.done, applyTotal = event.total)
        }

        is BatchMigrationEvent.Finished -> {
            copy(phase = BatchMigrationPhase.REPORT, report = event.report, confirmingMode = null)
        }
    }

private fun BatchMigrationUiState.reduceManual(event: BatchMigrationEvent.Manual): BatchMigrationUiState {
    val search = manualSearch

    return when (event) {
        is BatchMigrationEvent.ManualSearchOpened -> {
            val item = items.firstOrNull { candidate -> candidate.key == event.key }

            if (item == null || item.status.isPending) {
                this
            } else {
                copy(manualSearch = BatchManualSearch(item = item.key, query = item.title, isSearching = true))
            }
        }

        is BatchMigrationEvent.ManualQueryChanged -> {
            copy(manualSearch = search?.copy(query = event.query))
        }

        BatchMigrationEvent.ManualQuerySubmitted -> {
            copy(manualSearch = search?.copy(isSearching = true, hasFailed = false, hasNoChapters = false))
        }

        is BatchMigrationEvent.ManualResults -> {
            copy(manualSearch = search?.copy(isSearching = false, results = event.results, hasFailed = event.hasFailed))
        }

        is BatchMigrationEvent.ManualCandidatePicked -> {
            copy(manualSearch = search?.copy(isPreparing = true, hasNoChapters = false))
        }

        BatchMigrationEvent.ManualPrepareFailed -> {
            copy(manualSearch = search?.copy(isPreparing = false, hasNoChapters = true))
        }

        BatchMigrationEvent.ManualSearchDismissed -> {
            copy(manualSearch = null)
        }
    }
}
