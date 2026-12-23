package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.MergedMemberRecord
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * J2K's merged sources sheet: the members of [mergeKey], their priority, info member and chapter updates. As in J2K,
 * every change refreshes the merged work with [refresh], so the details screen shows the new chapters and details.
 */
class MergedSourcesViewModel(
    private val mergeKey: WorkKey,
    private val repository: MergeRepository,
    private val sourceName: (sourceId: Long) -> String,
    private val refresh: suspend (WorkKey) -> Unit = {},
    private val deleteDownloads: suspend (chapterPaths: List<String>) -> Unit = {},
) : ViewModel() {
    private val _state = MutableStateFlow(MergedSourcesUiState())
    private var members: List<MergedMemberRecord> = emptyList()

    val state: StateFlow<MergedSourcesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { reload() }
    }

    fun onEvent(event: MergedSourcesEvent) {
        when (event) {
            MergedSourcesEvent.Opened -> {
                viewModelScope.launch { reload() }
            }

            is MergedSourcesEvent.Moved -> {
                save(moved(key = event.key, isUp = event.isUp))
            }

            is MergedSourcesEvent.InfoPicked -> {
                save(members.map { member -> member.copy(isInfo = member.memberKey == event.key) })
            }

            is MergedSourcesEvent.UpdatesToggled -> {
                save(
                    members.map { member ->
                        if (member.memberKey == event.key) {
                            member.copy(getChapterUpdates = !member.getChapterUpdates)
                        } else {
                            member
                        }
                    },
                )
            }

            is MergedSourcesEvent.RemoveAsked -> {
                _state.update { current ->
                    current.copy(pendingRemoval = current.rows.firstOrNull { row -> row.key == event.key })
                }
            }

            MergedSourcesEvent.RemoveConfirmed -> {
                removePending()
            }

            MergedSourcesEvent.UnmergeAsked -> {
                _state.update { current -> current.copy(isUnmergeAsked = true) }
            }

            MergedSourcesEvent.UnmergeConfirmed -> {
                unmerge()
            }

            MergedSourcesEvent.DialogDismissed -> {
                _state.update { current -> current.copy(pendingRemoval = null, isUnmergeAsked = false) }
            }

            MergedSourcesEvent.RestoredOpened -> {
                _state.update { current -> current.copy(restoredKey = null) }
            }
        }
    }

    // Priorities are renumbered from 0 so equal ones can't get in the way, as J2K's moveMember does.
    private fun moved(
        key: WorkKey,
        isUp: Boolean,
    ): List<MergedMemberRecord> {
        val index = members.indexOfFirst { member -> member.memberKey == key }
        val target = if (isUp) index - 1 else index + 1

        if (index < 0 || target !in members.indices) return members

        return members
            .toMutableList()
            .apply { add(target, removeAt(index)) }
            .mapIndexed { priority, member -> member.copy(priority = priority) }
    }

    private fun save(updated: List<MergedMemberRecord>) {
        if (updated == members) return

        viewModelScope.launch {
            repository.replaceMembers(mergeKey = mergeKey, members = updated)
            reload()
            refresh(mergeKey)
        }
    }

    private fun removePending() {
        val removal = _state.value.pendingRemoval ?: return

        _state.update { current -> current.copy(pendingRemoval = null) }

        if (!_state.value.isRemovable) return

        viewModelScope.launch {
            // The removed member's chapters leave the merge with their downloads; the downloads go first, while the
            // chapters that name them are still stored.
            deleteDownloads(repository.chapterPaths(mergeKey = mergeKey, memberKey = removal.key))
            repository.deleteMember(mergeKey = mergeKey, memberKey = removal.key)
            reload()
            refresh(mergeKey)
        }
    }

    private fun unmerge() {
        _state.update { current -> current.copy(isUnmergeAsked = false) }
        viewModelScope.launch {
            deleteDownloads(repository.chapterPaths(mergeKey))
            val restored = repository.unmerge(mergeKey)

            _state.update { current -> current.copy(restoredKey = restored) }
        }
    }

    private suspend fun reload() {
        members = repository.getMembers(mergeKey)
        _state.update { current ->
            current.copy(
                isLoading = false,
                rows =
                    members.map { member ->
                        MergedSourceRow(
                            key = member.memberKey,
                            title = member.title,
                            sourceName = sourceName(member.memberKey.sourceId),
                            isInfo = member.isInfo,
                            hasChapterUpdates = member.getChapterUpdates,
                        )
                    },
            )
        }
    }
}
