package eu.kanade.tachiyomi.ui.start

import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Inject
class StartViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(StartUiState())

    val state: StateFlow<StartUiState> = mutableState.asStateFlow()

    fun onEvent(event: StartEvent) {
        mutableState.update { it.reduce(event) }
    }
}
