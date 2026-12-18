package eu.kanade.tachiyomi.feature.settings.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** J2K's DebugController: the build and device facts, read once when the page opens. */
@Inject
class DebugInfoViewModel(
    reader: DebugInfoReader,
) : ViewModel() {
    private val _state = MutableStateFlow(DebugInfoUiState())

    val state: StateFlow<DebugInfoUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val info = reader.read()

            _state.value = DebugInfoUiState(info = info)
        }
    }
}
