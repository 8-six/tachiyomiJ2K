@file:Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.

package eu.kanade.tachiyomi.core.preferences

@Suppress("ComplexInterface") // J2K groups these preference accessors in one interface.
interface DownloadBackupPreferences {
    fun backupsDirectory(): Preference<String>

    fun downloadsDirectory(): Preference<String>

    fun downloadOnlyOverWifi(): Preference<Boolean>

    fun folderPerManga(): Preference<Boolean>

    fun numberOfBackups(): Preference<Int>

    fun backupInterval(): Preference<Int>

    fun removeAfterReadSlots(): Preference<Int>

    fun removeAfterMarkedAsRead(): Preference<Boolean>

    fun libraryUpdateInterval(): Preference<Int>

    fun migrationSourceOrder(): Preference<Int>

    fun saveChaptersAsCBZ(): Preference<Boolean>

    fun splitTallImages(): Preference<Boolean>

    @Suppress("FunctionNameMaxLength") // J2K preference accessor name is part of the parity contract.
    fun numberOfConcurrentSourceDownloads(): Preference<Int>

    @Suppress("FunctionNameMaxLength") // J2K preference accessor name is part of the parity contract.
    fun numberOfConcurrentPageDownloads(): Preference<Int>

    fun downloadNewChapters(): Preference<Boolean>

    @Suppress("FunctionNameMaxLength") // J2K preference accessor name is part of the parity contract.
    fun downloadNewChaptersInCategories(): Preference<Set<String>>

    fun excludeCategoriesInDownloadNew(): Preference<Set<String>>

    fun autoDownloadWhileReading(): Preference<Int>

    fun migrateFlags(): Preference<Int>

    fun migrationSources(): Preference<String>

    fun useSourceWithMost(): Preference<Boolean>

    fun skipPreMigration(): Preference<Boolean>

    fun defaultMangaOrder(): Preference<String>

    fun refreshCoversToo(): Preference<Boolean>
}
