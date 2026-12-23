package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The rows of Settings > Backup and storage, with J2K's keys: the backups, then the folders and caches. */
object SettingsBackupItems {
    val create =
        item(
            key = "pref_create_backup",
            titleRes = R.string.create_backup,
            summaryRes = R.string.can_be_used_to_restore,
        )

    val restore =
        item(
            key = "pref_restore_backup",
            titleRes = R.string.restore_backup,
            summaryRes = R.string.restore_from_backup_file,
        )

    val exportDatabase =
        item(
            key = "pref_export_database",
            titleRes = R.string.export_database,
            summaryRes = R.string.export_database_summary,
        )

    val interval =
        item(
            key = PreferenceKeys.BACKUP_INTERVAL,
            titleRes = R.string.backup_frequency,
            categoryRes = R.string.automatic_backups,
        )

    // An action: the system folder picker sets it, so it has no default to restore from the row.
    val location =
        item(
            key = PreferenceKeys.BACKUP_DIRECTORY,
            titleRes = R.string.backup_location,
            categoryRes = R.string.automatic_backups,
        )

    val slots =
        item(
            key = PreferenceKeys.NUMBER_OF_BACKUPS,
            titleRes = R.string.max_auto_backups,
            categoryRes = R.string.automatic_backups,
        )

    // An action: it opens the download storage page, which picks the folder and moves nothing by itself.
    val downloadLocation =
        item(
            key = PreferenceKeys.DOWNLOADS_DIRECTORY,
            titleRes = R.string.download_location,
            categoryRes = R.string.storage,
        )

    // An action as well: it opens the same storage page, where the usage of each work folder is listed.
    val storageUsage =
        item(
            key = "pref_storage_usage",
            titleRes = R.string.storage_usage,
            summaryRes = R.string.storage_usage_summary,
            categoryRes = R.string.storage,
        )

    /** J2K's row has no key of its own; this one is only for search and the highlight. */
    val refreshDownloads =
        item(
            key = "force_download_cache_refresh",
            titleRes = R.string.force_download_cache_refresh,
            summaryRes = R.string.force_download_cache_refresh_summary,
            categoryRes = R.string.storage,
        )

    val cleanDownloadedChapters =
        item(
            key = "clean_downloaded_chapters",
            titleRes = R.string.clean_up_downloaded_chapters,
            summaryRes = R.string.delete_unused_chapters,
            categoryRes = R.string.storage,
        )

    val clearChapterCache =
        item(
            key = "pref_clear_cache_key",
            titleRes = R.string.clear_chapter_cache,
            categoryRes = R.string.storage,
        )

    /** J2K's two cover cleanups are one row: Coil's disk cache keeps library and browse covers together. */
    val clearCoverCache =
        item(
            key = "clear_cached_not_library",
            titleRes = R.string.clear_cover_cache,
            summaryRes = R.string.clear_cover_cache_summary,
            categoryRes = R.string.storage,
        )

    private val storage: List<SettingsItem> =
        listOf(
            downloadLocation,
            storageUsage,
            refreshDownloads,
            cleanDownloadedChapters,
            clearChapterCache,
            clearCoverCache,
        )

    val all: List<SettingsItem> = listOf(create, restore, exportDatabase, interval, location, slots) + storage

    /** Rows that run an action instead of holding a value. */
    val actionKeys: Set<String> =
        setOf(create.key, restore.key, exportDatabase.key, location.key) + storage.map { item -> item.key }

    private fun item(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
        @StringRes categoryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.BACKUP,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = categoryRes,
    )
}
