package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.MergedMemberRecord
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * J2K's merged sources sheet: the members of [mergeKey], their priority, info member and chapter updates. As in J2K,
 * every change refreshes the merged work with [refresh], so the details screen shows the new chapters and details.
 * [sourceName] is null for a source that is not installed; [sourceLanguage] tells two sources of one name apart.
 */
class MergedSourcesViewModel(
    private val mergeKey: WorkKey,
    private val repository: MergeRepository,
    private val sourceName: (sourceId: Long) -> String?,
    private val sourceLanguage: (sourceId: Long) -> String? = { null },
    private val refresh: suspend (WorkKey) -> Unit = {},
    private val deleteDownloads: suspend (chapterPaths: List<String>) -> Unit = {},
) : ViewModel() {
    private val _state = MutableStateFlow(MergedSourcesUiState())
    private val writes = Mutex()
    private var members: List<MergedMemberRecord> = emptyList()
    private var refreshing: Job? = null

    val state: StateFlow<MergedSourcesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { reload() }
    }

    fun onEvent(event: MergedSourcesEvent) {
        when (event) {
            MergedSourcesEvent.Opened -> viewModelScope.launch { reload() }
            MergedSourcesEvent.RestoredOpened -> _state.update { current -> current.copy(restoredKey = null) }
            is MergedSourcesEvent.Change -> onChange(event)
            is MergedSourcesEvent.Question -> onQuestion(event)
        }
    }

    private fun onChange(event: MergedSourcesEvent.Change) {
        when (event) {
            is MergedSourcesEvent.Moved -> {
                _state.update { current -> current.copy(rows = current.rows.moved(key = event.key, by = event.by)) }
            }

            MergedSourcesEvent.OrderSettled -> {
                save(members.inOrderOf(_state.value.rows))
            }

            is MergedSourcesEvent.InfoPicked -> {
                save(members.map { member -> member.copy(isInfo = member.memberKey == event.key) })
            }

            is MergedSourcesEvent.UpdatesToggled -> {
                save(
                    members.map { member ->
                        val isToggled = member.memberKey == event.key

                        member.copy(getChapterUpdates = member.getChapterUpdates != isToggled)
                    },
                )
            }
        }
    }

    private fun onQuestion(event: MergedSourcesEvent.Question) {
        when (event) {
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

            is MergedSourcesEvent.UnmergeConfirmed -> {
                unmerge(event.isKeepingAll)
            }

            MergedSourcesEvent.DialogDismissed -> {
                _state.update { current -> current.copy(pendingRemoval = null, isUnmergeAsked = false) }
            }
        }
    }

    // The list shows the change at once, so the next one builds on it while this one is being written.
    private fun save(updated: List<MergedMemberRecord>) {
        if (updated == members) return

        refreshing?.cancel()
        members = updated
        _state.update { current ->
            current.copy(rows = current.rows.mapNotNull { row -> updated.recordOf(row.key)?.let(row::updatedBy) })
        }

        viewModelScope.launch {
            writes.withLock { repository.replaceMembers(mergeKey = mergeKey, members = updated) }
            refreshMerge()
        }
    }

    private fun removePending() {
        val removal = _state.value.pendingRemoval ?: return

        _state.update { current -> current.copy(pendingRemoval = null) }

        if (!_state.value.isRemovable) return

        refreshing?.cancel()
        viewModelScope.launch {
            writes.withLock {
                // The removed member's chapters leave the merge with their downloads; the downloads go first, while
                // the chapters that name them are still stored.
                deleteDownloads(repository.chapterPaths(mergeKey = mergeKey, memberKey = removal.key))
                repository.deleteMember(mergeKey = mergeKey, memberKey = removal.key)
            }

            reload()
            refreshMerge()
        }
    }

    private fun unmerge(isKeepingAll: Boolean) {
        _state.update { current -> current.copy(isUnmergeAsked = false) }
        refreshing?.cancel()
        viewModelScope.launch {
            writes.withLock {
                deleteDownloads(repository.chapterPaths(mergeKey))
                val restored = repository.unmerge(mergeKey = mergeKey, isKeepingAll = isKeepingAll)

                _state.update { current -> current.copy(restoredKey = restored) }
            }
        }
    }

    // Only the last change's refresh runs to its end: the ones before it would show an order already gone.
    private fun refreshMerge() {
        refreshing?.cancel()
        _state.update { current -> current.copy(isRefreshing = true) }
        refreshing =
            viewModelScope.launch {
                refresh(mergeKey)
                reload()
                _state.update { current -> current.copy(isRefreshing = false, refreshCount = current.refreshCount + 1) }
            }
    }

    private suspend fun reload() {
        val stored = repository.getMembers(mergeKey)
        val counts = repository.chapterCounts(mergeKey)

        val runs = mergedChapterRuns(counts.mapValues { (_, chapters) -> chapters.usedNumbers })

        val rows =
            stored.map { member ->
                member.toRow(
                    sourceName = sourceName(member.memberKey.sourceId),
                    usedCount = counts[member.memberKey]?.used ?: 0,
                    runs = runs,
                )
            }

        members = stored
        _state.update { current ->
            current.copy(
                isLoading = false,
                rows = rows.toldApart(sourceLanguage).coloredAs(current.rows),
            )
        }
    }
}
