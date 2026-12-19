package eu.kanade.tachiyomi.feature.settings.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** J2K's ClearDatabasePresenter: sources with non-library works, multi-select, sort and a confirmed clear. */
@Inject
class ClearDatabaseViewModel(
    private val sources: ClearDatabaseSources,
) : ViewModel() {
    private val _state = MutableStateFlow(ClearDatabaseUiState())

    val state: StateFlow<ClearDatabaseUiState> = _state.asStateFlow()

    init {
        reload()
    }

    fun onEvent(event: ClearDatabaseEvent) {
        when (event) {
            is ClearDatabaseEvent.Toggle -> {
                _state.update { state ->
                    state.copy(selected = state.selected xor event.sourceId)
                }
            }

            ClearDatabaseEvent.SelectAll -> {
                _state.update { state -> state.copy(selected = state.allIds()) }
            }

            ClearDatabaseEvent.SelectInverse -> {
                _state.update { state ->
                    state.copy(selected = state.allIds() - state.selected)
                }
            }

            ClearDatabaseEvent.SelectUninstalled -> {
                _state.update { state ->
                    state.copy(selected = state.uninstalledIds())
                }
            }

            is ClearDatabaseEvent.Sort -> {
                sort(event.sort)
            }

            ClearDatabaseEvent.ClearRequested -> {
                _state.update { state ->
                    state.copy(isConfirmVisible = state.canClear())
                }
            }

            is ClearDatabaseEvent.KeepReadChanged -> {
                _state.update { state ->
                    state.copy(isKeepingRead = event.isKeepingRead)
                }
            }

            ClearDatabaseEvent.ClearDismissed -> {
                _state.update { state -> state.copy(isConfirmVisible = false) }
            }

            ClearDatabaseEvent.ClearConfirmed -> {
                clear()
            }

            ClearDatabaseEvent.CompletedShown -> {
                _state.update { state -> state.copy(isCompleted = false) }
            }
        }
    }

    private fun sort(sort: ClearDatabaseSort) {
        // J2K clears the selection when the order changes.
        _state.update { state ->
            state.copy(sort = sort, sources = state.sources.sortedBy(sort), selected = emptySet())
        }
    }

    private fun clear() {
        val current = _state.value

        if (!current.canClear()) return

        _state.update { state -> state.copy(isConfirmVisible = false, isClearing = true) }
        viewModelScope.launch {
            sources.clear(sourceIds = current.selected, isKeepingRead = current.isKeepingRead)
            val loaded = sources.load()

            _state.update { state ->
                state.copy(
                    sources = loaded.sortedBy(state.sort),
                    selected = emptySet(),
                    isClearing = false,
                    isCompleted = true,
                )
            }
        }
    }

    private fun reload() {
        viewModelScope.launch {
            val loaded = sources.load()

            _state.update { state ->
                state.copy(isLoading = false, sources = loaded.sortedBy(state.sort), selected = emptySet())
            }
        }
    }

    private fun ClearDatabaseUiState.canClear(): Boolean = selected.isNotEmpty() && !isClearing

    private fun ClearDatabaseUiState.allIds(): Set<Long> = sources.mapTo(LinkedHashSet()) { source -> source.id }

    private fun ClearDatabaseUiState.uninstalledIds(): Set<Long> =
        sources.filterNot { source -> source.isInstalled }.mapTo(LinkedHashSet()) { source -> source.id }

    private infix fun Set<Long>.xor(id: Long): Set<Long> = if (id in this) this - id else this + id

    private fun List<ClearDatabaseSource>.sortedBy(sort: ClearDatabaseSort): List<ClearDatabaseSource> =
        when (sort) {
            ClearDatabaseSort.ALPHABETICAL -> {
                sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { source -> source.name })
            }

            ClearDatabaseSort.MOST_ENTRIES -> {
                sortedWith(
                    compareByDescending<ClearDatabaseSource> { source -> source.works }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { source -> source.name },
                )
            }
        }
}
