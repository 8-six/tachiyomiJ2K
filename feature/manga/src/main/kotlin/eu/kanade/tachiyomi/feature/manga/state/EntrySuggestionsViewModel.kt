package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.Job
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
 * J2K's suggestions and related rows of the details screen. Both load once per screen, when the rows come on screen,
 * and stop with the screen; the cards say which works the library already holds.
 */
class EntrySuggestionsViewModel(
    private val key: WorkKey,
    private val loader: EntrySuggestionsLoader,
    private val editing: LibraryEditingRepository,
    libraryIndex: Flow<EntryLibraryIndex>,
) : ViewModel() {
    private val found = MutableStateFlow(opening())
    private var rowJob: Job? = null
    private var title: String? = null

    val state: StateFlow<EntrySuggestions> =
        combine(found, libraryIndex.onStart { emit(EntryLibraryIndex.EMPTY) }) { current, index ->
            current.copy(items = index.mark(current.items), relations = index.mark(current.relations))
        }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = found.value)

    fun onEvent(event: EntrySuggestionsEvent) {
        when (event) {
            is EntrySuggestionsEvent.Shown -> {
                if (title == null) {
                    title = event.title
                    loadRow()
                    loadRelations(event.title)
                }
            }

            is EntrySuggestionsEvent.Retried -> {
                title = event.title

                if (rowJob?.isActive != true) loadRow()
            }

            is EntrySuggestionsEvent.Clicked -> {
                open(event.suggestion)
            }

            is EntrySuggestionsEvent.RowToggled -> {
                toggleRow(event.isEnabled)
            }

            EntrySuggestionsEvent.EntryOpened -> {
                found.update { current -> current.copy(openedEntry = null) }
            }

            EntrySuggestionsEvent.SearchOpened -> {
                found.update { current -> current.copy(searchedTitle = null) }
            }
        }
    }

    // A row that will be searched for takes its room from the first frame; offline only cached answers can show.
    private fun opening(): EntrySuggestions {
        val isToggleable = key.sourceId != LOCAL_SOURCE_ID && key.sourceId != MERGED_SOURCE_ID
        val isEnabled = loader.isRowEnabled
        val isSearched = isToggleable && isEnabled && loader.isNetworkAllowed()

        return EntrySuggestions(
            status = if (isSearched) EntrySuggestions.Status.PENDING else EntrySuggestions.Status.HIDDEN,
            isRowToggleable = isToggleable,
            isRowEnabled = isEnabled,
        )
    }

    private fun loadRow() {
        val title = title ?: return
        val current = found.value

        if (!current.isRowToggleable || !current.isRowEnabled) return

        val isNetworkAllowed = loader.isNetworkAllowed()

        rowJob =
            viewModelScope.launch {
                // Offline, only cached answers can show, so the row does not flash a spinner.
                if (isNetworkAllowed) found.update { state -> state.copy(status = EntrySuggestions.Status.LOADING) }
                val items = loader.row(work = SuggestedWork(key, listOf(title)), isNetworkAllowed = isNetworkAllowed)

                found.update { state -> state.withFound(items) }
            }
    }

    private fun loadRelations(title: String) {
        viewModelScope.launch {
            val relations =
                loader.relations(work = SuggestedWork(key, listOf(title)), isNetworkAllowed = loader.isNetworkAllowed())

            found.update { state -> state.copy(relations = relations.orEmpty()) }
        }
    }

    private fun toggleRow(isEnabled: Boolean) {
        loader.setRowEnabled(isEnabled)
        found.update { state -> state.copy(isRowEnabled = isEnabled) }

        if (isEnabled) {
            loadRow()
        } else {
            rowJob?.cancel()
            rowJob = null
            found.update { state -> state.copy(status = EntrySuggestions.Status.HIDDEN, items = emptyList()) }
        }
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

    private fun EntrySuggestions.withFound(found: List<EntrySuggestion>?): EntrySuggestions =
        when {
            found == null -> {
                copy(status = EntrySuggestions.Status.FAILED, items = emptyList())
            }

            found.isEmpty() -> {
                val kept =
                    if (status == EntrySuggestions.Status.LOADING) {
                        EntrySuggestions.Status.EMPTY
                    } else {
                        EntrySuggestions.Status.HIDDEN
                    }

                copy(status = kept, items = emptyList())
            }

            else -> {
                copy(status = EntrySuggestions.Status.LOADED, items = found)
            }
        }
}
