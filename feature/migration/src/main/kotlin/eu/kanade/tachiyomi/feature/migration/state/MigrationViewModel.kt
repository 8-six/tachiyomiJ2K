package eu.kanade.tachiyomi.feature.migration.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.core.data.migration.MigrationDestinationPrepareOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationChapterNumber
import eu.kanade.tachiyomi.domain.migration.MigrationConflict
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult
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
            -> {}
        }
    }

    private fun onOptionsChanged(event: MigrationOptionsEvent) {
        settings.write(_state.value.options.values)

        when (event) {
            is MigrationOptionsEvent.FlagToggled -> {
                if (_state.value.selectedDestination != null) schedulePlan()
            }

            is MigrationOptionsEvent.SourceToggled -> {
                onEvent(MigrationEvent.OnlineSearchRequested)
            }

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
                onEvent(
                    MigrationEvent.OptionsLoaded(
                        MigrationOptions(
                            values = settings.read(),
                            sources =
                                store.sources(candidates.sourceKind).map { option ->
                                    MigrationSourceRow(id = option.id, name = option.name, language = option.language)
                                },
                        ),
                    ),
                )
                onEvent(MigrationEvent.OnlineSearchRequested)
            }
        }
    }

    private fun runOnlineSearch() {
        onlineJob?.cancel()
        onlineJob =
            viewModelScope.launch {
                val current = _state.value
                val result = store.onlineCandidates(source, current.options.search(current.query.ifBlank { null }))

                if (result == null) {
                    onlineByKey = emptyMap()
                    onEvent(MigrationEvent.OnlineFailed)
                } else {
                    onlineByKey = result.candidates.associate { scored -> scored.candidate.key to scored.candidate }
                    onEvent(
                        MigrationEvent.OnlineLoaded(
                            candidates =
                                result.candidates.map { scored ->
                                    MigrationCandidateRow(
                                        key = scored.candidate.key,
                                        title = scored.candidate.title,
                                        author = scored.candidate.author,
                                        sourceName = scored.candidate.sourceName,
                                    )
                                },
                            failedSources = result.failedSources,
                        ),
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
                val isReady =
                    online == null ||
                        store.prepareOnlineDestination(online) == MigrationDestinationPrepareOutcome.Ready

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

    private fun MigrationPlan.toSummary(): MigrationPlanSummary =
        MigrationPlanSummary(
            destinationTitle = destination.title,
            chapters = chapters.size,
            history = history.size,
            categories = categories,
            tracking = tracking.size,
            downloads = downloads.size,
            unmatchedChapters = unmatched.sourceChapters.size,
            conflicts = conflicts.map(::conflictRow),
            unmatchedTitles = unmatched.sourceChapterTitles,
        )

    private fun MigrationPlanningResult.Rejection.toError(): MigrationError =
        when (this) {
            is MigrationPlanningResult.Rejection.FormatMismatch -> MigrationError.FORMAT_MISMATCH
            is MigrationPlanningResult.Rejection.SameWork -> MigrationError.SAME_WORK
        }

    private fun MigrationApplyReport.toSummary(destinationTitle: String): MigrationApplySummary =
        MigrationApplySummary(
            destinationTitle = destinationTitle,
            writtenChapters = writtenChapters,
            writtenHistoryEntries = writtenHistoryEntries,
            linkedCategories = linkedCategories,
            writtenTracking = writtenTracking,
            downloadsReassociated = downloadRelocation.reassociatedOrExisting,
            downloadsFailed = downloadRelocation.failed,
        )

    private companion object {
        const val FRACTION_DIGITS = 3

        fun conflictRow(conflict: MigrationConflict): MigrationConflictRow =
            when (conflict) {
                is MigrationConflict.DuplicateChapterNumber -> {
                    MigrationConflictRow(
                        kind = MigrationConflictKind.DUPLICATE_DESTINATION_NUMBER,
                        number = chapterNumber(conflict.number),
                        count = conflict.destinationPaths.size,
                    )
                }

                is MigrationConflict.DuplicateChapterTitle -> {
                    MigrationConflictRow(
                        kind = MigrationConflictKind.DUPLICATE_DESTINATION_TITLE,
                        target = conflict.normalizedTitle,
                        count = conflict.destinationPaths.size,
                    )
                }

                is MigrationConflict.DuplicateSourceChapterNumber -> {
                    MigrationConflictRow(
                        kind = MigrationConflictKind.DUPLICATE_SOURCE_NUMBER,
                        number = chapterNumber(conflict.number),
                        count = conflict.sourcePaths.size,
                    )
                }

                is MigrationConflict.ExistingChapterState -> {
                    MigrationConflictRow(
                        kind = MigrationConflictKind.EXISTING_CHAPTER_STATE,
                        target = conflict.destinationPath,
                    )
                }

                is MigrationConflict.ExistingHistory -> {
                    MigrationConflictRow(
                        kind = MigrationConflictKind.EXISTING_HISTORY,
                        target = conflict.destinationPath,
                    )
                }
            }

        fun chapterNumber(number: MigrationChapterNumber): String =
            if (number.fraction == 0) {
                number.whole.toString()
            } else {
                val fraction =
                    number.fraction
                        .toString()
                        .padStart(FRACTION_DIGITS, '0')
                        .trimEnd('0')

                "${number.whole}.$fraction"
            }
    }
}
