package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The rows of Settings > Storage, with J2K's keys. */
object SettingsStorageItems {
    // An action: it opens the download storage page, which picks the folder and moves nothing by itself.
    val downloadLocation =
        item(
            key = PreferenceKeys.DOWNLOADS_DIRECTORY,
            titleRes = R.string.download_location,
            categoryRes = R.string.downloads,
        )

    // An action as well: it opens the same storage page, where the usage of each work folder is listed.
    val storageUsage =
        item(
            key = "pref_storage_usage",
            titleRes = R.string.storage_usage,
            summaryRes = R.string.storage_usage_summary,
            categoryRes = R.string.downloads,
        )

    /** J2K's row has no key of its own; this one is only for search and the highlight. */
    val refreshDownloads =
        item(
            key = "force_download_cache_refresh",
            titleRes = R.string.force_download_cache_refresh,
            summaryRes = R.string.force_download_cache_refresh_summary,
            categoryRes = R.string.downloads,
        )

    val cleanDownloadedChapters =
        item(
            key = "clean_downloaded_chapters",
            titleRes = R.string.clean_up_downloaded_chapters,
            summaryRes = R.string.delete_unused_chapters,
            categoryRes = R.string.downloads,
        )

    val clearChapterCache =
        item(
            key = "pref_clear_cache_key",
            titleRes = R.string.clear_chapter_cache,
            categoryRes = R.string.caches,
        )

    /** J2K's two cover cleanups are one row: Coil's disk cache keeps library and browse covers together. */
    val clearCoverCache =
        item(
            key = "clear_cached_not_library",
            titleRes = R.string.clear_cover_cache,
            summaryRes = R.string.clear_cover_cache_summary,
            categoryRes = R.string.caches,
        )

    val all: List<SettingsItem> =
        listOf(
            downloadLocation,
            storageUsage,
            refreshDownloads,
            cleanDownloadedChapters,
            clearChapterCache,
            clearCoverCache,
        )

    /** Every row runs an action or opens a page; none holds a value. */
    val actionKeys: Set<String> = all.map { item -> item.key }.toSet()

    private fun item(
        key: String,
        @StringRes titleRes: Int,
        @StringRes categoryRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.STORAGE,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = categoryRes,
    )
}
