package eu.kanade.tachiyomi.feature.recents.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Reads and writes the J2K Recents display options; the three screens follow the same preferences. */
@Inject
class RecentsOptionsViewModel(
    private val preferences: Preferences,
    private val history: HistoryRepository,
) : ViewModel() {
    val options: StateFlow<RecentsOptions> =
        combine(
            flow = generalOptions(),
            flow2 = historyOptions(),
            flow3 = updatesOptions(),
        ) { general, history, updates ->
            updates.copy(
                downloadButtons = general.downloadButtons,
                isRemoveButtonShown = general.isRemoveButtonShown,
                isReadShownInAll = general.isReadShownInAll,
                isTitleFirst = general.isTitleFirst,
                isUniformCovers = general.isUniformCovers,
                isOutlineOnCovers = general.isOutlineOnCovers,
                historyGrouping = history.historyGrouping,
                isHistoryCollapsed = history.isHistoryCollapsed,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, RecentsOptions())

    fun onEvent(event: RecentsOptionsEvent) {
        when (event) {
            is RecentsOptionsEvent.DownloadButtonsShown -> preferences.showRecentsDownloads().set(event.mode)
            is RecentsOptionsEvent.RemoveButtonShown -> preferences.showRecentsRemHistory().set(event.isShown)
            is RecentsOptionsEvent.ReadShownInAll -> preferences.showReadInAllRecents().set(event.isShown)
            is RecentsOptionsEvent.TitleFirst -> preferences.showTitleFirstInRecents().set(event.isFirst)
            is RecentsOptionsEvent.UniformCovers -> preferences.uniformGrid().set(event.isUniform)
            is RecentsOptionsEvent.OutlineOnCovers -> preferences.outlineOnCovers().set(event.isOutlined)
            is RecentsOptionsEvent.HistoryGrouping -> preferences.groupChaptersHistory().set(event.grouping)
            is RecentsOptionsEvent.HistoryCollapsed -> preferences.collapseGroupedHistory().set(event.isCollapsed)
            is RecentsOptionsEvent.UpdatedTimeShown -> preferences.showUpdatedTime().set(event.isShown)
            is RecentsOptionsEvent.SortedByFetch -> preferences.sortFetchedTime().set(event.isSorted)
            is RecentsOptionsEvent.UpdatesCollapsed -> preferences.collapseGroupedUpdates().set(event.isCollapsed)
            RecentsOptionsEvent.HistoryCleared -> viewModelScope.launch { history.clearHistory() }
        }
    }

    private fun generalOptions(): Flow<RecentsOptions> =
        combine(
            flow = preferences.showRecentsDownloads().changes(),
            flow2 = preferences.showRecentsRemHistory().changes(),
            flow3 = preferences.showReadInAllRecents().changes(),
            flow4 = preferences.showTitleFirstInRecents().changes(),
        ) { downloads, removeShown, readShown, titleFirst ->
            RecentsOptions(
                downloadButtons = downloads,
                isRemoveButtonShown = removeShown,
                isReadShownInAll = readShown,
                isTitleFirst = titleFirst,
            )
        }.combine(
            combine(
                flow = preferences.uniformGrid().changes(),
                flow2 = preferences.outlineOnCovers().changes(),
            ) { isUniform, isOutlined -> CoverOptions(isUniform = isUniform, isOutlined = isOutlined) },
        ) { general, covers ->
            general.copy(isUniformCovers = covers.isUniform, isOutlineOnCovers = covers.isOutlined)
        }

    private fun historyOptions() =
        combine(
            flow = preferences.groupChaptersHistory().changes(),
            flow2 = preferences.collapseGroupedHistory().changes(),
        ) { grouping, collapsed -> RecentsOptions(historyGrouping = grouping, isHistoryCollapsed = collapsed) }

    private data class CoverOptions(
        val isUniform: Boolean,
        val isOutlined: Boolean,
    )

    private fun updatesOptions() =
        combine(
            flow = preferences.showUpdatedTime().changes(),
            flow2 = preferences.sortFetchedTime().changes(),
            flow3 = preferences.collapseGroupedUpdates().changes(),
        ) { timeShown, byFetch, collapsed ->
            RecentsOptions(isUpdatedTimeShown = timeShown, isSortedByFetch = byFetch, isUpdatesCollapsed = collapsed)
        }
}
