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

/**
 * J2K's MergeSearchController pick: merges the tapped work into [baseKey], then refreshes the merged work with
 * [refresh] so it opens with chapters, as J2K's merge does. A failed refresh leaves the merge in place.
 */
class MergePickViewModel(
    private val baseKey: WorkKey,
    private val repository: MergeRepository,
    private val refresh: suspend (WorkKey) -> Unit = {},
) : ViewModel() {
    private val _state = MutableStateFlow(MergePickUiState())

    val state: StateFlow<MergePickUiState> = _state.asStateFlow()

    fun pick(other: WorkKey) {
        viewModelScope.launch {
            val merged = repository.merge(baseKey = baseKey, otherKey = other)

            merged?.let { key -> refresh(key) }

            _state.update { MergePickUiState(mergedKey = merged, isRejected = merged == null) }
        }
    }

    fun consume() {
        _state.update { MergePickUiState() }
    }
}
