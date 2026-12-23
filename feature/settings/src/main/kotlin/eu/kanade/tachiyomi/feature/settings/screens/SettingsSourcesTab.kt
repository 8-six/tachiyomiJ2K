package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadItems

/** The tabs of the Sources and downloads page. */
enum class SettingsSourcesTab(
    @StringRes val titleRes: Int,
) {
    SOURCES(R.string.sources),
    DOWNLOADS(R.string.downloads),
    ;

    companion object {
        /** The tab that holds the row a search opened, so the page starts there. */
        fun holding(highlightKey: String?): SettingsSourcesTab =
            if (highlightKey in SettingsDownloadItems.keys) DOWNLOADS else SOURCES
    }
}
