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
 * J2K's MergeSearchController pick, of several works at once: they join [baseKey] in the order they were tapped, then
 * the merged work is refreshed with [refresh] so it opens with chapters, as J2K's merge does. A failed refresh leaves
 * the merge in place.
 */
class MergePickViewModel(
    private val baseKey: WorkKey,
    private val repository: MergeRepository,
    private val refresh: suspend (WorkKey) -> Unit = {},
) : ViewModel() {
    private val _state = MutableStateFlow(MergePickUiState(members = setOf(baseKey)))

    val state: StateFlow<MergePickUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val members = repository.getMembers(baseKey).map { member -> member.memberKey }

            _state.update { current -> current.copy(members = current.members + members) }
        }
    }

    fun toggle(key: WorkKey) {
        _state.update { current ->
            when {
                current.isMerging || key in current.members -> current
                key in current.picked -> current.copy(picked = current.picked - key)
                else -> current.copy(picked = current.picked + key)
            }
        }
    }

    fun clear() {
        _state.update { current -> if (current.isMerging) current else current.copy(picked = emptyList()) }
    }

    fun merge() {
        val picked = _state.value.picked

        if (picked.isEmpty() || _state.value.isMerging) return

        _state.update { current -> current.copy(isMerging = true) }
        viewModelScope.launch {
            var merged: WorkKey? = null
            var rejected = 0

            for (key in picked) {
                // The first one that fits makes the merged work, which takes the others.
                val joined = repository.merge(baseKey = merged ?: baseKey, otherKey = key)

                if (joined == null) rejected++ else merged = joined
            }

            merged?.let { key -> refresh(key) }
            _state.update { current ->
                current.copy(
                    picked = emptyList(),
                    isMerging = false,
                    result = MergePickResult(mergedKey = merged, rejectedCount = rejected),
                )
            }
        }
    }

    fun consumeResult() {
        _state.update { current -> current.copy(result = null) }
    }
}
