package eu.kanade.tachiyomi.feature.migration.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.migration.MigrationAutoMatch
import eu.kanade.tachiyomi.core.data.migration.MigrationDestinationPrepareOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MigrationViewModel(
    private val source: WorkKey,
    private val store: MigrationStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val settings: MigrationSettings = InMemoryMigrationSettings(),
    private val trackers: MigrationTrackers = MigrationTrackers.None,
    private val receipts: MigrationReceipts = MigrationReceipts(),
) : ViewModel() {
    private val _state = MutableStateFlow(MigrationUiState())

    val state: StateFlow<MigrationUiState> = _state.asStateFlow()

    private var planJob: Job? = null
    private var onlineJob: Job? = null
    private var onlineByKey: Map<WorkKey, MigrationOnlineCandidate> = emptyMap()

    // Destinations already read from their source: a new box only builds the plan again.
    private val preparedKeys = mutableSetOf<WorkKey>()

    init {
        load()
    }

    fun onEvent(event: MigrationEvent) {
        val before = _state.value

        _state.update { state -> state.reduce(event) }

        when (event) {
            is MigrationEvent.DestinationSelected,
            MigrationEvent.PlanRetried,
            -> {
                if (_state.value.isPlanning) schedulePlan()
            }

            MigrationEvent.StartClicked -> {
                if (_state.value.isSearching) runAutomaticSearch()
            }

            MigrationEvent.QuerySubmitted -> {
                runOnlineSearch()
            }

            MigrationEvent.ApplyRequested -> {
                val mode = before.confirming

                if (mode != null && _state.value.isApplying && !before.isApplying) apply(mode)
            }

            is MigrationEvent.Options -> {
                settings.write(_state.value.options.values)

                if (event.event is MigrationOptionsEvent.FlagToggled && _state.value.isPlanning) schedulePlan()
            }

            is MigrationEvent.Loaded,
            MigrationEvent.Missing,
            is MigrationEvent.OnlineLoaded,
            MigrationEvent.OnlineFailed,
            is MigrationEvent.PageOpened,
            is MigrationEvent.PlanBuilt,
            is MigrationEvent.PlanRejected,
            is MigrationEvent.Applied,
            is MigrationEvent.ApplyFailed,
            is MigrationEvent.QueryChanged,
            is MigrationEvent.OptionsLoaded,
            is MigrationEvent.ConfirmRequested,
            MigrationEvent.ConfirmDismissed,
            -> {}
        }
    }

    // The search starts at once: J2K's options step is a page of the sheet, for whoever wants other sources.
    private fun load() {
        viewModelScope.launch {
            val work = store.describe(source)
            val candidates = store.candidates(source)

            if (work == null || candidates == null) {
                onEvent(MigrationEvent.Missing)
            } else {
                val options = store.sources(work.kind)
                val names = options.associate { option -> option.id to option.name }
                val rows =
                    candidates.candidates.map { scored ->
                        MigrationCandidateRow(
                            key = scored.candidate.key,
                            title = scored.candidate.title,
                            author = scored.candidate.author,
                            chapterCount = scored.candidate.chapterCount,
                            sourceName = names[scored.candidate.key.sourceId],
                            coverUrl = scored.candidate.coverUrl,
                        )
                    }

                onEvent(MigrationEvent.Loaded(work = work.toSide(), libraryRows = rows))
                onEvent(
                    MigrationEvent.OptionsLoaded(
                        migrationOptions(
                            values = settings.read(),
                            sources =
                                options.map { option ->
                                    MigrationSourceRow(id = option.id, name = option.name, language = option.language)
                                },
                            browse = settings.browseChoices(),
                        ),
                    ),
                )
                onEvent(MigrationEvent.StartClicked)
            }
        }
    }

    private fun runAutomaticSearch() {
        onlineJob?.cancel()
        planJob?.cancel()
        onlineJob =
            viewModelScope.launch {
                when (val match = store.autoMatch(source, _state.value.options.search())) {
                    is MigrationAutoMatch.Found -> {
                        val others = match.alternatives.filter { candidate -> candidate.key != match.destination.key }

                        preparedKeys += match.destination.key
                        showOnline(candidates = listOf(match.destination) + others, failedSources = match.failedSources)

                        if (_state.value.destination == null) {
                            onEvent(MigrationEvent.DestinationSelected(match.destination.key))
                        }
                    }

                    is MigrationAutoMatch.NotFound -> {
                        showOnline(candidates = match.alternatives, failedSources = match.failedSources)
                    }

                    MigrationAutoMatch.Missing -> {
                        showOnlineFailure()
                    }
                }
            }
    }

    private fun showOnline(
        candidates: List<MigrationOnlineCandidate>,
        failedSources: Int,
    ) {
        onlineByKey = candidates.associateBy { candidate -> candidate.key }
        onEvent(
            MigrationEvent.OnlineLoaded(
                rows = candidates.map { candidate -> candidate.toRow() },
                failedSources = failedSources,
            ),
        )
    }

    private fun showOnlineFailure() {
        onlineByKey = emptyMap()
        onEvent(MigrationEvent.OnlineFailed)
    }

    private fun runOnlineSearch() {
        onlineJob?.cancel()
        onlineJob =
            viewModelScope.launch {
                val current = _state.value
                val result = store.onlineCandidates(source, current.options.search(current.query.ifBlank { null }))

                if (result == null) {
                    showOnlineFailure()
                } else {
                    showOnline(
                        candidates = result.candidates.map { scored -> scored.candidate },
                        failedSources = result.failedSources,
                    )
                }
            }
    }

    private fun schedulePlan() {
        val destination = _state.value.destination?.key ?: return
        val online = onlineByKey[destination]

        planJob?.cancel()
        planJob =
            viewModelScope.launch {
                val isReady = online == null || destination in preparedKeys || prepare(online)

                if (isReady) {
                    onEvent(plannedEvent(destination))
                } else {
                    onEvent(MigrationEvent.PlanRejected(MigrationError.DESTINATION_FETCH_FAILED))
                }
            }
    }

    // The plan shown is the one of a move; a copy only keeps what the move would leave.
    private suspend fun plannedEvent(destination: WorkKey): MigrationEvent =
        when (val outcome = plan(destination = destination, mode = MigrationMode.MOVE)) {
            is MigrationPlanOutcome.Planned -> {
                MigrationEvent.PlanBuilt(
                    plan = outcome.toSummary(),
                    destination = store.describe(destination)?.run { toSide().withReadsOf(outcome.plan) },
                )
            }

            is MigrationPlanOutcome.Rejected -> {
                MigrationEvent.PlanRejected(outcome.reason.toError())
            }

            MigrationPlanOutcome.Missing -> {
                MigrationEvent.PlanRejected(MigrationError.ENTRY_MISSING)
            }
        }

    private suspend fun plan(
        destination: WorkKey,
        mode: MigrationMode,
    ): MigrationPlanOutcome =
        store.plan(
            source = source,
            destination = destination,
            mode = mode,
            now = clock(),
            flags = _state.value.options.values.flags,
        )

    private suspend fun prepare(candidate: MigrationOnlineCandidate): Boolean {
        val isReady = store.prepareOnlineDestination(candidate) == MigrationDestinationPrepareOutcome.Ready

        if (isReady) preparedKeys += candidate.key

        return isReady
    }

    // Closing the sheet clears this ViewModel, which must not stop the work halfway between its two places.
    private fun apply(mode: MigrationMode) {
        val work = _state.value.work ?: return
        val destination = _state.value.destination ?: return

        viewModelScope.launch {
            withContext(NonCancellable) {
                val planned = plan(destination = destination.key, mode = mode) as? MigrationPlanOutcome.Planned
                val report = planned?.let { ready -> store.apply(ready.plan).getOrNull() }

                if (report == null) {
                    onEvent(MigrationEvent.ApplyFailed(MigrationError.APPLY_FAILED))
                } else {
                    val receipt =
                        migrationReceipt(
                            source = work,
                            destination = destination,
                            plan = planned.plan,
                            report = report,
                            trackers = trackers,
                        )

                    receipts.record(receipt)
                    onEvent(MigrationEvent.Applied(receipt))
                }
            }
        }
    }
}
