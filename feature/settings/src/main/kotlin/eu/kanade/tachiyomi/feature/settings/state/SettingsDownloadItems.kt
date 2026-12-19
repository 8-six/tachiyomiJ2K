package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The rows of Settings > Downloads, in J2K's page order. */
object SettingsDownloadItems {
    // An action: it opens the download storage page, which picks the folder and moves nothing by itself.
    val location = item(PreferenceKeys.DOWNLOADS_DIRECTORY, R.string.download_location)

    // An action as well: it opens the same storage page, where the usage of each work folder is listed.
    val storageUsage =
        item(
            key = "pref_storage_usage",
            titleRes = R.string.storage_usage,
            summaryRes = R.string.storage_usage_summary,
        )

    val onlyOverWifi = item(PreferenceKeys.DOWNLOAD_ONLY_OVER_WIFI, R.string.only_download_over_wifi)

    val saveAsCbz = item("save_chapter_as_cbz", R.string.save_chapters_as_cbz)

    val splitTallImages =
        item(
            key = "split_tall_images",
            titleRes = R.string.split_tall_images,
            summaryRes = R.string.split_tall_images_summary,
        )

    val concurrentSources =
        item(
            key = "concurrent_source_downloads",
            titleRes = R.string.concurrent_source_downloads,
            summaryRes = R.string.concurrent_source_downloads_summary,
        )

    val concurrentPages =
        item(
            key = "concurrent_page_downloads",
            titleRes = R.string.concurrent_page_downloads,
            summaryRes = R.string.concurrent_page_downloads_summary,
        )

    val removeWhenMarkedRead =
        item(
            key = PreferenceKeys.REMOVE_AFTER_MARKED_AS_READ,
            titleRes = R.string.remove_when_marked_as_read,
            categoryRes = R.string.remove_after_read,
        )

    val removeAfterRead =
        item(
            key = PreferenceKeys.REMOVE_AFTER_READ_SLOTS,
            titleRes = R.string.remove_after_read,
            categoryRes = R.string.remove_after_read,
        )

    val removeExcludedCategories =
        item(
            key = "remove_exclude_categories",
            titleRes = R.string.pref_remove_exclude_categories,
            categoryRes = R.string.remove_after_read,
        )

    val removeBookmarked =
        item(
            key = "pref_remove_bookmarked",
            titleRes = R.string.allow_deleting_bookmarked_chapters,
            categoryRes = R.string.remove_after_read,
        )

    val downloadNew =
        item(
            key = PreferenceKeys.DOWNLOAD_NEW,
            titleRes = R.string.download_new_chapters,
            categoryRes = R.string.download_new_chapters,
        )

    val downloadNewCategories =
        item(
            key = "download_new_categories",
            titleRes = R.string.categories,
            categoryRes = R.string.download_new_chapters,
        )

    val downloadAhead =
        item(
            key = "auto_download_while_reading",
            titleRes = R.string.auto_download_while_reading,
            categoryRes = R.string.download_ahead,
        )

    val deleteRemoved =
        item(
            key = PreferenceKeys.DELETE_REMOVED_CHAPTERS,
            titleRes = R.string.delete_removed_chapters,
            summaryRes = R.string.delete_downloaded_if_removed_online,
            categoryRes = R.string.automatic_removal,
        )

    val all: List<SettingsItem> =
        listOf(
            location,
            storageUsage,
            onlyOverWifi,
            saveAsCbz,
            splitTallImages,
            concurrentSources,
            concurrentPages,
            removeWhenMarkedRead,
            removeAfterRead,
            removeExcludedCategories,
            removeBookmarked,
            downloadNew,
            downloadNewCategories,
            downloadAhead,
            deleteRemoved,
        )

    private fun item(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
        @StringRes categoryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.DOWNLOADS,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = categoryRes,
    )
}
