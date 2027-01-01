package eu.kanade.tachiyomi.feature.browse.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The settings screen of one extension source or LNReader plugin, as J2K's source preferences screen. */
class SourceSettingsViewModel(
    private val sourceId: Long,
    private val repository: SourceSettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SourceSettingsUiState())

    // Changes are stored one at a time so the list shown is always the one after the last change.
    private val writes = Mutex()

    val state: StateFlow<SourceSettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = repository.load(sourceId)

            _state.update { state -> state.loaded(settings) }
        }
    }

    fun onEvent(event: SourceSettingsEvent) {
        _state.update { state -> state.reduce(event) }

        when (event) {
            is SourceSettingsEvent.Changed -> {
                viewModelScope.launch {
                    writes.withLock {
                        val settings = repository.apply(sourceId = sourceId, change = event.change)

                        _state.update { state -> state.loaded(settings) }
                    }
                }
            }

            SourceSettingsEvent.ClearCookiesClicked -> {
                viewModelScope.launch {
                    val notice = SourceSettingsNotice.CookiesCleared(repository.clearCookies(sourceId))

                    _state.update { state -> state.copy(notice = notice) }
                }
            }

            is SourceSettingsEvent.DialogOpened,
            SourceSettingsEvent.DialogDismissed,
            SourceSettingsEvent.NoticeShown,
            -> {
                // The state alone changes.
            }
        }
    }
}
