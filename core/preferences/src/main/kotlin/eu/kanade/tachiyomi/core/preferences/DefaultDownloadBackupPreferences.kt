package eu.kanade.tachiyomi.core.preferences

@Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.
internal class DefaultDownloadBackupPreferences(
    private val store: PreferenceStore,
    private val defaults: PreferenceDefaults,
) : DownloadBackupPreferences {
    override fun backupsDirectory(): Preference<String> =
        store.getString(
            key = PreferenceKeys.BACKUP_DIRECTORY,
            defaultValue = defaults.backupDirectory,
        )

    override fun downloadsDirectory(): Preference<String> =
        store.getString(
            key = PreferenceKeys.DOWNLOADS_DIRECTORY,
            defaultValue = defaults.downloadsDirectory,
        )

    override fun downloadOnlyOverWifi(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.DOWNLOAD_ONLY_OVER_WIFI,
            true,
        )

    override fun folderPerManga(): Preference<Boolean> = store.getBoolean("create_folder_per_manga", false)

    override fun numberOfBackups(): Preference<Int> = store.getInt(PreferenceKeys.NUMBER_OF_BACKUPS, 2)

    override fun backupInterval(): Preference<Int> = store.getInt(PreferenceKeys.BACKUP_INTERVAL, 0)

    override fun removeAfterReadSlots(): Preference<Int> = store.getInt(PreferenceKeys.REMOVE_AFTER_READ_SLOTS, -1)

    override fun removeAfterMarkedAsRead(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.REMOVE_AFTER_MARKED_AS_READ,
            false,
        )

    override fun libraryUpdateInterval(): Preference<Int> =
        store.getInt(
            PreferenceKeys.LIBRARY_UPDATE_INTERVAL,
            PreferenceNumbers.LIBRARY_UPDATE_INTERVAL_HOURS,
        )

    override fun migrationSourceOrder(): Preference<Int> =
        store.getInt(
            "migration_source_order",
            PreferenceValues.MigrationSourceOrder.Alphabetically.value,
        )

    override fun saveChaptersAsCBZ(): Preference<Boolean> = store.getBoolean("save_chapter_as_cbz", true)

    override fun splitTallImages(): Preference<Boolean> = store.getBoolean("split_tall_images", false)

    override fun numberOfConcurrentSourceDownloads(): Preference<Int> =
        store.getInt(
            "concurrent_source_downloads",
            PreferenceNumbers.CONCURRENT_DOWNLOADS,
        )

    override fun numberOfConcurrentPageDownloads(): Preference<Int> =
        store.getInt(
            "concurrent_page_downloads",
            PreferenceNumbers.CONCURRENT_DOWNLOADS,
        )

    override fun downloadNewChapters(): Preference<Boolean> = store.getBoolean(PreferenceKeys.DOWNLOAD_NEW, false)

    override fun downloadNewChaptersInCategories(): Preference<Set<String>> =
        store.getStringSet(
            "download_new_categories",
            emptySet(),
        )

    override fun excludeCategoriesInDownloadNew(): Preference<Set<String>> =
        store.getStringSet(
            "download_new_categories_exclude",
            emptySet(),
        )

    override fun autoDownloadWhileReading(): Preference<Int> = store.getInt("auto_download_while_reading", 0)

    override fun migrateFlags(): Preference<Int> = store.getInt("migrate_flags", Int.MAX_VALUE)

    override fun migrationSources(): Preference<String> = store.getString(key = "migrate_sources", defaultValue = "")

    override fun useSourceWithMost(): Preference<Boolean> = store.getBoolean("use_source_with_most", false)

    override fun skipPreMigration(): Preference<Boolean> = store.getBoolean(PreferenceKeys.SKIP_PRE_MIGRATION, false)

    override fun defaultMangaOrder(): Preference<String> =
        store.getString(
            key = "default_manga_order",
            defaultValue = "",
        )

    override fun refreshCoversToo(): Preference<Boolean> = store.getBoolean(PreferenceKeys.REFRESH_COVERS_TOO, true)
}
