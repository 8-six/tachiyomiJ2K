package eu.kanade.tachiyomi.feature.migration.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.migration.MigrationAutoMatch
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchReport
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchResult
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchRunner
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchSelection
import eu.kanade.tachiyomi.core.data.migration.MigrationDestinationPrepareOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.data.migration.MigrationWorkSummary
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationSourceOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * J2K's `MigrationListController`: searches each work in turn with the pre-migration options, lets the user skip,
 * search manually or migrate one row now, then applies the rest and shows one report for every work.
 */
class BatchMigrationViewModel(
    private val sources: List<WorkKey>,
    private val store: MigrationStore,
    private val settings: MigrationSettings = InMemoryMigrationSettings(),
    clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _state = MutableStateFlow(BatchMigrationUiState())

    val state: StateFlow<BatchMigrationUiState> = _state.asStateFlow()

    private val runner = MigrationBatchRunner(store = store, clock = clock)
    private val recorded = mutableListOf<Recorded>()
    private var manualCandidates: Map<WorkKey, MigrationOnlineCandidate> = emptyMap()
    private val applying = Mutex()
    private var searchJob: Job? = null
    private var manualJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: BatchMigrationEvent) {
        val before = _state.value

        _state.update { state -> state.reduce(event) }

        when (event) {
            is BatchMigrationEvent.Options -> {
                settings.write(_state.value.options.values)
            }

            BatchMigrationEvent.StartClicked -> {
                if (before.phase != _state.value.phase) runSearches()
            }

            is BatchMigrationEvent.MigrateNowClicked -> {
                migrateNow(key = event.key, mode = event.mode)
            }

            BatchMigrationEvent.ApplyConfirmed -> {
                val mode = before.confirmingMode

                if (mode != null && _state.value.phase == BatchMigrationPhase.APPLYING) applyAll(mode)
            }

            is BatchMigrationEvent.ManualSearchOpened,
            BatchMigrationEvent.ManualQuerySubmitted,
            -> {
                runManualSearch()
            }

            is BatchMigrationEvent.ManualCandidatePicked -> {
                pickManual(event.candidate)
            }

            BatchMigrationEvent.ManualSearchDismissed -> {
                manualJob?.cancel()
            }

            is BatchMigrationEvent.Internal,
            is BatchMigrationEvent.SkipClicked,
            is BatchMigrationEvent.ApplyAllClicked,
            BatchMigrationEvent.ConfirmDismissed,
            BatchMigrationEvent.OptionsRequested,
            BatchMigrationEvent.OptionsClosed,
            BatchMigrationEvent.StopRequested,
            BatchMigrationEvent.StopDismissed,
            is BatchMigrationEvent.ManualQueryChanged,
            is BatchMigrationEvent.ManualResults,
            BatchMigrationEvent.ManualPrepareFailed,
            -> {}
        }
    }

    private fun load() {
        viewModelScope.launch {
            val summaries = sources.distinct().map { key -> key to store.describe(key) }
            val kinds = summaries.mapNotNull { (_, summary) -> summary?.kind }.distinct()
            val rows =
                kinds
                    .asSequence()
                    .flatMap { kind -> store.sources(kind) }
                    .distinctBy { option -> option.id }
                    .map { option -> option.toSourceRow() }
                    .toList()

            val options = migrationOptions(values = settings.read(), sources = rows, browse = settings.browseChoices())

            onEvent(
                BatchMigrationEvent.Loaded(
                    options = options,
                    items = summaries.map { (key, summary) -> summary?.toItem() ?: missingItem(key) },
                ),
            )

            if (options.values.isPreMigrationSkipped) runSearches()
        }
    }

    private fun runSearches() {
        searchJob?.cancel()
        searchJob =
            viewModelScope.launch {
                val waiting = _state.value.items.filter { item -> item.status == BatchMigrationStatus.WAITING }

                for (item in waiting) {
                    // Left out while it waited.
                    if (_state.value.statusOf(item.key) != BatchMigrationStatus.WAITING) continue

                    onEvent(BatchMigrationEvent.ItemSearching(item.key))

                    val match = store.autoMatch(item.key, _state.value.options.search())

                    // Left out while it was searched, or matched by hand.
                    if (_state.value.statusOf(item.key) == BatchMigrationStatus.SEARCHING) {
                        onEvent(matched(key = item.key, match = match))
                    }
                }

                if (_state.value.items.isEmpty()) finish()
            }
    }

    private fun matched(
        key: WorkKey,
        match: MigrationAutoMatch,
    ): BatchMigrationEvent.ItemMatched =
        when (match) {
            is MigrationAutoMatch.Found -> {
                BatchMigrationEvent.ItemMatched(
                    key = key,
                    status = BatchMigrationStatus.FOUND,
                    destination = match.destination.toRow(chapterCount = match.chapterCount),
                )
            }

            is MigrationAutoMatch.NotFound -> {
                BatchMigrationEvent.ItemMatched(key = key, status = BatchMigrationStatus.NOT_FOUND)
            }

            MigrationAutoMatch.Missing -> {
                BatchMigrationEvent.ItemMatched(key = key, status = BatchMigrationStatus.MISSING)
            }
        }

    private fun migrateNow(
        key: WorkKey,
        mode: MigrationMode,
    ) {
        applyInTurn {
            // Gone when an earlier tap, or migrating all, already took it.
            val item =
                _state.value
                    .takeIf { current -> current.phase != BatchMigrationPhase.REPORT }
                    ?.run { items.firstOrNull { candidate -> candidate.key == key } }

            val destination = item?.foundDestination

            if (destination != null) applyOne(item = item, destination = destination, mode = mode)
        }
    }

    private suspend fun applyOne(
        item: BatchMigrationItem,
        destination: WorkKey,
        mode: MigrationMode,
    ) {
        val report =
            runner.apply(
                selections = listOf(MigrationBatchSelection(source = item.key, destination = destination)),
                mode = mode,
                flags = _state.value.options.values.flags,
            )

        recorded += Recorded(item = item, result = report.results.single(), mode = mode)
        onEvent(BatchMigrationEvent.ItemRemoved(item.key))

        if (_state.value.items.isEmpty() && _state.value.isSearchFinished) finish()
    }

    private fun applyAll(mode: MigrationMode) {
        searchJob?.cancel()
        applyInTurn {
            val items = _state.value.items
            val selections =
                items.map { item ->
                    MigrationBatchSelection(
                        source = item.key,
                        destination = item.foundDestination,
                    )
                }

            val report =
                runner.apply(
                    selections = selections,
                    mode = mode,
                    flags = _state.value.options.values.flags,
                    onProgress = { done ->
                        onEvent(BatchMigrationEvent.ApplyProgress(done = done, total = items.size))
                    },
                )

            for ((item, result) in items.zip(report.results)) {
                recorded += Recorded(item = item, result = result, mode = mode)
            }

            finish()
        }
    }

    // One migration at a time: a second run over the same work would move what the first one just wrote.
    private fun applyInTurn(apply: suspend () -> Unit) {
        viewModelScope.launch { applying.withLock { apply() } }
    }

    private fun runManualSearch() {
        val search = _state.value.manualSearch ?: return

        manualJob?.cancel()
        manualJob =
            viewModelScope.launch {
                val found = store.onlineCandidates(search.item, _state.value.options.search(search.query))
                val candidates = found?.candidates.orEmpty().map { scored -> scored.candidate }

                manualCandidates = candidates.associateBy { candidate -> candidate.key }
                onEvent(
                    BatchMigrationEvent.ManualResults(
                        results = candidates.map { candidate -> candidate.toRow() },
                        hasFailed = found == null,
                    ),
                )
            }
    }

    private fun pickManual(key: WorkKey) {
        val search = _state.value.manualSearch ?: return
        val candidate = manualCandidates[key] ?: return

        manualJob?.cancel()
        manualJob =
            viewModelScope.launch {
                val isReady = store.prepareOnlineDestination(candidate) == MigrationDestinationPrepareOutcome.Ready
                val chapterCount = if (isReady) store.describe(candidate.key)?.chapterCount ?: 0 else 0

                if (chapterCount == 0) {
                    onEvent(BatchMigrationEvent.ManualPrepareFailed)
                } else {
                    onEvent(
                        BatchMigrationEvent.ItemMatched(
                            key = search.item,
                            status = BatchMigrationStatus.FOUND,
                            destination = candidate.toRow(chapterCount = chapterCount),
                        ),
                    )
                    onEvent(BatchMigrationEvent.ManualSearchDismissed)
                }
            }
    }

    private fun finish() {
        val report = MigrationBatchReport(recorded.map { entry -> entry.result })
        val rows = recorded.map { entry -> entry.toRow() }

        onEvent(
            BatchMigrationEvent.Finished(
                BatchMigrationReportSummary(
                    migrated = report.migrated,
                    skipped =
                        rows.count { row ->
                            row.outcome == BatchMigrationOutcomeKind.SKIPPED ||
                                row.outcome == BatchMigrationOutcomeKind.NOT_FOUND
                        },
                    failed = rows.count { row -> row.outcome == BatchMigrationOutcomeKind.FAILED },
                    totals =
                        MigrationApplySummary(
                            writtenChapters = report.writtenChapters,
                            writtenHistoryEntries = report.writtenHistoryEntries,
                            linkedCategories = report.linkedCategories,
                            writtenTracking = report.writtenTracking,
                            downloadsReassociated = report.downloadsReassociated,
                            downloadsFailed = report.downloadsFailed,
                        ),
                    rows = rows,
                ),
            ),
        )
    }

    private data class Recorded(
        val item: BatchMigrationItem,
        val result: MigrationBatchResult,
        val mode: MigrationMode,
    ) {
        fun toRow(): BatchMigrationReportRow {
            val outcome =
                when (result.outcome) {
                    is MigrationBatchOutcome.Migrated -> {
                        if (mode ==
                            MigrationMode.COPY
                        ) {
                            BatchMigrationOutcomeKind.COPIED
                        } else {
                            BatchMigrationOutcomeKind.MIGRATED
                        }
                    }

                    MigrationBatchOutcome.Skipped -> {
                        when (item.status) {
                            BatchMigrationStatus.NOT_FOUND -> BatchMigrationOutcomeKind.NOT_FOUND

                            BatchMigrationStatus.MISSING -> BatchMigrationOutcomeKind.FAILED

                            BatchMigrationStatus.WAITING,
                            BatchMigrationStatus.SEARCHING,
                            BatchMigrationStatus.FOUND,
                            BatchMigrationStatus.SKIPPED,
                            -> BatchMigrationOutcomeKind.SKIPPED
                        }
                    }

                    is MigrationBatchOutcome.Failed -> {
                        BatchMigrationOutcomeKind.FAILED
                    }
                }

            return BatchMigrationReportRow(
                title = item.title,
                outcome = outcome,
                destinationTitle = item.destination?.title.takeIf { result.outcome is MigrationBatchOutcome.Migrated },
            )
        }
    }

    private companion object {
        fun MigrationWorkSummary.toItem(): BatchMigrationItem =
            BatchMigrationItem(
                key = key,
                title = title,
                sourceName = sourceName,
                chapterCount = chapterCount,
                coverUrl = coverUrl,
            )

        fun missingItem(key: WorkKey): BatchMigrationItem =
            BatchMigrationItem(key = key, title = key.path, status = BatchMigrationStatus.MISSING)
    }
}

private fun MigrationSourceOption.toSourceRow(): MigrationSourceRow =
    MigrationSourceRow(id = id, name = name, language = language)
