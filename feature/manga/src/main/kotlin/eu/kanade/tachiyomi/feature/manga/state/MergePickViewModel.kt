package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** J2K's MergeSearchController pick: merges the tapped work into [baseKey]. */
class MergePickViewModel(
    private val baseKey: WorkKey,
    private val repository: MergeRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(MergePickUiState())

    val state: StateFlow<MergePickUiState> = _state.asStateFlow()

    fun pick(other: WorkKey) {
        viewModelScope.launch {
            val merged = repository.merge(baseKey = baseKey, otherKey = other)

            _state.update { MergePickUiState(mergedKey = merged, isRejected = merged == null) }
        }
    }

    fun consume() {
        _state.update { MergePickUiState() }
    }
}
