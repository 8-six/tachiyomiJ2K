package eu.kanade.tachiyomi.feature.migration.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.migration.MigrationAutoMatch
import eu.kanade.tachiyomi.core.data.migration.MigrationDestinationPrepareOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MigrationViewModel(
    private val source: WorkKey,
    private val store: MigrationStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val settings: MigrationSettings = InMemoryMigrationSettings(),
) : ViewModel() {
    private val _state = MutableStateFlow(MigrationUiState())

    val state: StateFlow<MigrationUiState> = _state.asStateFlow()

    private var plan: MigrationPlan? = null
    private var planJob: Job? = null
    private var onlineJob: Job? = null
    private var onlineByKey: Map<WorkKey, MigrationOnlineCandidate> = emptyMap()

    // Destinations already read from their source: a new mode or box only builds the plan again.
    private val preparedKeys = mutableSetOf<WorkKey>()

    init {
        load()
    }

    fun onEvent(event: MigrationEvent) {
        _state.update { state -> state.reduce(event) }

        when (event) {
            is MigrationEvent.DestinationSelected -> {
                schedulePlan()
            }

            is MigrationEvent.ModeSelected -> {
                if (_state.value.selectedDestination != null) schedulePlan()
            }

            MigrationEvent.StartClicked -> {
                if (_state.value.isSearchingOnline) runAutomaticSearch()
            }

            MigrationEvent.OnlineSearchRequested,
            MigrationEvent.QuerySubmitted,
            -> {
                runOnlineSearch()
            }

            MigrationEvent.ApplyRequested -> {
                applyPlan()
            }

            is MigrationEvent.Options -> {
                onOptionsChanged(event.event)
            }

            is MigrationEvent.Loaded,
            MigrationEvent.Missing,
            is MigrationEvent.OnlineLoaded,
            MigrationEvent.OnlineFailed,
            is MigrationEvent.PlanBuilt,
            is MigrationEvent.PlanRejected,
            is MigrationEvent.Applied,
            is MigrationEvent.ApplyFailed,
            is MigrationEvent.QueryChanged,
            is MigrationEvent.OptionsLoaded,
            MigrationEvent.ConfirmRequested,
            MigrationEvent.ConfirmDismissed,
            MigrationEvent.OptionsRequested,
            -> {}
        }
    }

    private fun onOptionsChanged(event: MigrationOptionsEvent) {
        settings.write(_state.value.options.values)

        when (event) {
            is MigrationOptionsEvent.FlagToggled -> {
                if (_state.value.selectedDestination != null) schedulePlan()
            }

            is MigrationOptionsEvent.SourceToggled,
            is MigrationOptionsEvent.SourcesMatched,
            is MigrationOptionsEvent.ExtraSearchChanged,
            is MigrationOptionsEvent.MostChaptersSelected,
            is MigrationOptionsEvent.SkipPreMigrationToggled,
            -> {}
        }
    }

    private fun load() {
        viewModelScope.launch {
            val candidates = store.candidates(source)

            if (candidates == null) {
                onEvent(MigrationEvent.Missing)
            } else {
                onEvent(
                    MigrationEvent.Loaded(
                        sourceTitle = candidates.sourceTitle,
                        sourceKind = candidates.sourceKind,
                        candidates =
                            candidates.candidates.map { scored ->
                                MigrationCandidateRow(
                                    key = scored.candidate.key,
                                    title = scored.candidate.title,
                                    author = scored.candidate.author,
                                    chapterCount = scored.candidate.chapterCount,
                                )
                            },
                    ),
                )
                val sources =
                    store.sources(candidates.sourceKind).map { option ->
                        MigrationSourceRow(id = option.id, name = option.name, language = option.language)
                    }

                val options =
                    migrationOptions(values = settings.read(), sources = sources, browse = settings.browseChoices())

                onEvent(MigrationEvent.OptionsLoaded(options))

                if (options.values.isPreMigrationSkipped) onEvent(MigrationEvent.StartClicked)
            }
        }
    }

    private fun runAutomaticSearch() {
        onlineJob?.cancel()
        planJob?.cancel()
        plan = null
        onlineJob =
            viewModelScope.launch {
                when (val match = store.autoMatch(source, _state.value.options.search())) {
                    is MigrationAutoMatch.Found -> {
                        val others = match.alternatives.filter { candidate -> candidate.key != match.destination.key }

                        preparedKeys += match.destination.key
                        showOnline(candidates = listOf(match.destination) + others, failedSources = match.failedSources)

                        if (_state.value.selectedDestination == null) {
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
                candidates =
                    candidates.map { candidate ->
                        MigrationCandidateRow(
                            key = candidate.key,
                            title = candidate.title,
                            author = candidate.author,
                            sourceName = candidate.sourceName,
                        )
                    },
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
        val destination = _state.value.selectedDestination ?: return
        val mode = _state.value.mode
        val flags = _state.value.options.values.flags
        val online = onlineByKey[destination]

        plan = null
        planJob?.cancel()
        planJob =
            viewModelScope.launch {
                val isReady = online == null || destination in preparedKeys || prepare(online)

                if (!isReady) {
                    onEvent(MigrationEvent.PlanRejected(MigrationError.DESTINATION_FETCH_FAILED))
                } else {
                    val outcome =
                        store.plan(
                            source = source,
                            destination = destination,
                            mode = mode,
                            now = clock(),
                            flags = flags,
                        )

                    when (outcome) {
                        is MigrationPlanOutcome.Planned -> {
                            plan = outcome.plan
                            onEvent(MigrationEvent.PlanBuilt(outcome.plan.toSummary()))
                        }

                        is MigrationPlanOutcome.Rejected -> {
                            onEvent(MigrationEvent.PlanRejected(outcome.reason.toError()))
                        }

                        MigrationPlanOutcome.Missing -> {
                            onEvent(MigrationEvent.PlanRejected(MigrationError.ENTRY_MISSING))
                        }
                    }
                }
            }
    }

    private suspend fun prepare(candidate: MigrationOnlineCandidate): Boolean {
        val isReady = store.prepareOnlineDestination(candidate) == MigrationDestinationPrepareOutcome.Ready

        if (isReady) preparedKeys += candidate.key

        return isReady
    }

    private fun applyPlan() {
        val current = plan ?: return

        viewModelScope.launch {
            store.apply(current).fold(
                onSuccess = { report ->
                    plan = null
                    onEvent(MigrationEvent.Applied(report.toSummary(destinationTitle = current.destination.title)))
                },
                onFailure = { _ ->
                    onEvent(MigrationEvent.ApplyFailed(MigrationError.APPLY_FAILED))
                },
            )
        }
    }
}
