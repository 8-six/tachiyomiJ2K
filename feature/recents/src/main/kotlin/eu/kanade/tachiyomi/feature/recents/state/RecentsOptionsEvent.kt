package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls

sealed interface RecentsOptionsEvent {
    data class DownloadButtonsShown(
        val mode: ShowRecentsDls,
    ) : RecentsOptionsEvent

    data class RemoveButtonShown(
        val isShown: Boolean,
    ) : RecentsOptionsEvent

    data class ReadShownInAll(
        val isShown: Boolean,
    ) : RecentsOptionsEvent

    data class TitleFirst(
        val isFirst: Boolean,
    ) : RecentsOptionsEvent

    data class UniformCovers(
        val isUniform: Boolean,
    ) : RecentsOptionsEvent

    data class OutlineOnCovers(
        val isOutlined: Boolean,
    ) : RecentsOptionsEvent

    data class HistoryGrouping(
        val grouping: GroupType,
    ) : RecentsOptionsEvent

    data class HistoryCollapsed(
        val isCollapsed: Boolean,
    ) : RecentsOptionsEvent

    data class UpdatedTimeShown(
        val isShown: Boolean,
    ) : RecentsOptionsEvent

    data class SortedByFetch(
        val isSorted: Boolean,
    ) : RecentsOptionsEvent

    data class UpdatesCollapsed(
        val isCollapsed: Boolean,
    ) : RecentsOptionsEvent

    /** Confirmed in the dialog: every read date and read time goes. */
    data object HistoryCleared : RecentsOptionsEvent
}
