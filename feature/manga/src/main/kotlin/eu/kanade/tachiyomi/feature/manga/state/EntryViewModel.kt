package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EntryViewModel(
    private val key: WorkKey,
    private val library: LibraryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(EntryUiState())

    val state: StateFlow<EntryUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun onEvent(event: EntryEvent) {
        _state.update { it.reduce(event) }

        // The reader saves progress while this screen stays in the back stack.
        if (event == EntryEvent.Resumed) load()
    }

    private fun load() {
        viewModelScope.launch {
            onEvent(library.getWork(key)?.let(EntryEvent::Loaded) ?: EntryEvent.Missing)
        }
    }
}
