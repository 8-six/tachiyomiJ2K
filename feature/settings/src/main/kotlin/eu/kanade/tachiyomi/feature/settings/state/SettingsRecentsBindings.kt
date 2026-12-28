package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

/** The preferences behind Settings > Recents; the Recents and History pages read the same keys. */
internal class SettingsRecentsBindings(
    preferences: Preferences,
) {
    private val collapseDay = preferences.collapseGroupedUpdates()
    private val downloadButton = preferences.showRecentsDownloads()
    private val sortByFetch = preferences.sortFetchedTime()
    private val historyGrouping = preferences.groupChaptersHistory()
    private val collapseHistory = preferences.collapseGroupedHistory()

    val bound: List<Preference<*>> =
        listOf(collapseDay, downloadButton, sortByFetch, historyGrouping, collapseHistory)

    fun load(): SettingsRecentsState =
        SettingsRecentsState(
            isDayCollapsed = collapseDay.get(),
            downloadButton = downloadButton.get(),
            isSortedByFetch = sortByFetch.get(),
            historyGrouping = historyGrouping.get(),
            isHistoryCollapsed = collapseHistory.get(),
        )

    fun persist(event: SettingsEvent.Recents) {
        when (event) {
            is SettingsEvent.DayCollapseChanged -> collapseDay.set(event.isEnabled)
            is SettingsEvent.RecentsDownloadButtonChanged -> downloadButton.set(event.shown)
            is SettingsEvent.FetchSortChanged -> sortByFetch.set(event.isEnabled)
            is SettingsEvent.HistoryGroupingChanged -> historyGrouping.set(event.grouping)
            is SettingsEvent.HistoryCollapseChanged -> collapseHistory.set(event.isEnabled)
        }
    }
}
