package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelItems

/** The tabs of the Reader page, in J2K's order. */
enum class SettingsReaderTab(
    @StringRes val titleRes: Int,
) {
    MANGA(R.string.manga),
    NOVEL(R.string.novel),
    ;

    companion object {
        /** The tab that holds the row a search opened, so the page starts there. */
        fun holding(highlightKey: String?): SettingsReaderTab =
            if (highlightKey in SettingsNovelItems.keys) NOVEL else MANGA
    }
}
