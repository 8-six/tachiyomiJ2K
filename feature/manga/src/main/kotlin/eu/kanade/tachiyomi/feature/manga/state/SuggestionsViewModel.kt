package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * J2K's `SuggestionsController`: a row of the work's own source's title search and one row per tracker with its
 * recommendations, each loading on its own. The screen was opened by the user, so it may use any network.
 */
class SuggestionsViewModel(
    private val request: SuggestionsRequest,
    private val loader: EntrySuggestionsLoader,
    private val editing: LibraryEditingRepository,
    libraryIndex: Flow<EntryLibraryIndex>,
) : ViewModel() {
    private val work = SuggestedWork(key = request.key, titles = listOf(request.title))
    private val found = MutableStateFlow(SuggestionsUiState(title = request.title))

    val state: StateFlow<SuggestionsUiState> =
        combine(found, libraryIndex.onStart { emit(EntryLibraryIndex.EMPTY) }) { current, index ->
            current.copy(rows = current.rows.map { row -> row.copy(items = index.mark(row.items)) })
        }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = found.value)

    init {
        viewModelScope.launch { loadRows() }
    }

    fun onEvent(event: SuggestionsEvent) {
        when (event) {
            is SuggestionsEvent.RowOpened -> {
                found.update { state -> state.copy(openedRowId = event.rowId) }
            }

            SuggestionsEvent.RowClosed -> {
                found.update { state -> state.copy(openedRowId = null) }
            }

            is SuggestionsEvent.RowRetried -> {
                found.value.rows
                    .firstOrNull { row -> row.id == event.rowId && row.status == SuggestionsRow.Status.FAILED }
                    ?.let { row -> viewModelScope.launch { load(row) } }
            }

            is SuggestionsEvent.Clicked -> {
                open(event.suggestion)
            }

            SuggestionsEvent.EntryOpened -> {
                found.update { state -> state.copy(openedEntry = null) }
            }

            SuggestionsEvent.SearchOpened -> {
                found.update { state -> state.copy(searchedTitle = null) }
            }
        }
    }

    private suspend fun loadRows() {
        // J2K leaves the source's row out for local and merged works, and for a source that is not installed.
        val sourceRow =
            request.sourceName
                ?.takeUnless { work.isLocal || work.isMerged }
                ?.let { name -> SuggestionsRow(name = name) }

        val trackerRows =
            loader.trackers(work).map { tracker -> SuggestionsRow(name = tracker.name, trackerId = tracker.id) }

        val rows = listOfNotNull(sourceRow) + trackerRows

        found.update { state -> state.copy(rows = rows, isLoadingRows = false) }
        rows.forEach { row -> viewModelScope.launch { load(row) } }
    }

    private suspend fun load(row: SuggestionsRow) {
        updateRow(row.id) { current -> current.copy(status = SuggestionsRow.Status.LOADING) }

        val trackerId = row.trackerId
        val items =
            if (trackerId == null) {
                loader.fromSource(work = work, isNetworkAllowed = true)
            } else {
                loader.fromTracker(work = work, trackerId = trackerId)
            }

        updateRow(row.id) { current ->
            if (items == null) {
                current.copy(status = SuggestionsRow.Status.FAILED, items = emptyList())
            } else {
                current.copy(status = SuggestionsRow.Status.LOADED, items = items)
            }
        }
    }

    private fun updateRow(
        id: String,
        change: (SuggestionsRow) -> SuggestionsRow,
    ) {
        found.update { state -> state.copy(rows = state.rows.map { row -> if (row.id == id) change(row) else row }) }
    }

    private fun open(suggestion: EntrySuggestion) {
        when (val target = suggestion.target) {
            is EntrySuggestionTarget.Work -> {
                viewModelScope.launch {
                    editing.storeSuggestion(suggestion = suggestion, target = target)
                    found.update { state -> state.copy(openedEntry = target.key) }
                }
            }

            is EntrySuggestionTarget.Tracker -> {
                found.update { state -> state.copy(searchedTitle = suggestion.title) }
            }
        }
    }
}
