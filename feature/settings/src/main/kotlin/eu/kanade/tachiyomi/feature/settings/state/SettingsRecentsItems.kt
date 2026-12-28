package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The rows of Settings > Recents, in page order. The keys without a constant were inline in J2K too. */
object SettingsRecentsItems {
    val collapseDay =
        SettingsItem(
            key = "group_chapters_updates",
            section = SettingsSection.RECENTS,
            titleRes = R.string.collapse_day_chapters,
            summaryRes = R.string.collapse_day_chapters_summary,
            categoryRes = R.string.recents_list,
        )

    val downloadButton =
        SettingsItem(
            key = PreferenceKeys.SHOW_DLS_IN_RECENTS,
            section = SettingsSection.RECENTS,
            titleRes = R.string.show_download_button,
            categoryRes = R.string.recents_list,
        )

    val sortByFetch =
        SettingsItem(
            key = "sort_fetched_time",
            section = SettingsSection.RECENTS,
            titleRes = R.string.sort_by_fetched_time,
            categoryRes = R.string.recents_list,
        )

    val historyGrouping =
        SettingsItem(
            key = "group_chapters_history_type",
            section = SettingsSection.RECENTS,
            titleRes = R.string.group_chapters_together,
            categoryRes = R.string.history,
        )

    val collapseHistory =
        SettingsItem(
            key = "collapse_group_history",
            section = SettingsSection.RECENTS,
            titleRes = R.string.collapse_grouped_chapters,
            categoryRes = R.string.history,
        )

    val clearHistory =
        SettingsItem(
            key = "clear_reading_history",
            section = SettingsSection.RECENTS,
            titleRes = R.string.clear_history,
            categoryRes = R.string.history,
        )

    val all: List<SettingsItem> =
        listOf(collapseDay, downloadButton, sortByFetch, historyGrouping, collapseHistory, clearHistory)

    val actionKeys: Set<String> = setOf(clearHistory.key)
}
