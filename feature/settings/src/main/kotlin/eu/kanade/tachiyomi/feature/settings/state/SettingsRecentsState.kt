package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls

/** The rows of Settings > Recents. `SettingsRecentsState()` holds J2K's defaults. */
data class SettingsRecentsState(
    val isDayCollapsed: Boolean = false,
    val downloadButton: ShowRecentsDls = ShowRecentsDls.All,
    val isSortedByFetch: Boolean = false,
    val historyGrouping: GroupType = GroupType.ByWeek,
    val isHistoryCollapsed: Boolean = true,
)

internal fun SettingsRecentsState.reduce(event: SettingsEvent.Recents): SettingsRecentsState =
    when (event) {
        is SettingsEvent.DayCollapseChanged -> copy(isDayCollapsed = event.isEnabled)
        is SettingsEvent.RecentsDownloadButtonChanged -> copy(downloadButton = event.shown)
        is SettingsEvent.FetchSortChanged -> copy(isSortedByFetch = event.isEnabled)
        is SettingsEvent.HistoryGroupingChanged -> copy(historyGrouping = event.grouping)
        is SettingsEvent.HistoryCollapseChanged -> copy(isHistoryCollapsed = event.isEnabled)
    }
