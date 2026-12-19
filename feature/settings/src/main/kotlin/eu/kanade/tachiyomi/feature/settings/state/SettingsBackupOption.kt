package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.backup.BackupConst
import eu.kanade.tachiyomi.feature.settings.R

/** J2K's "What do you want to backup?" list, in its order. Library entries are always in a backup. */
enum class SettingsBackupOption(
    @param:StringRes val titleRes: Int,
    val flag: Int,
    val isOnByDefault: Boolean = true,
) {
    LIBRARY_ENTRIES(R.string.library_entries, flag = 0),
    CATEGORIES(R.string.categories, BackupConst.BACKUP_CATEGORY),
    CHAPTERS(R.string.chapters, BackupConst.BACKUP_CHAPTER),
    TRACKING(R.string.tracking, BackupConst.BACKUP_TRACK),
    HISTORY(R.string.history, BackupConst.BACKUP_HISTORY),
    CUSTOM_INFO(R.string.custom_manga_info, BackupConst.BACKUP_CUSTOM_INFO),
    READ_MANGA(R.string.all_read_manga, BackupConst.BACKUP_READ_MANGA),
    APP_SETTINGS(R.string.app_settings, BackupConst.BACKUP_APP_PREFS),
    SOURCE_SETTINGS(R.string.source_settings, BackupConst.BACKUP_SOURCE_PREFS),
    EXTENSION_REPOS(R.string.extension_repos, BackupConst.BACKUP_EXTENSION_REPOS),

    /** Tracker login tokens and other `__PRIVATE_` keys; off by default, as in J2K. */
    PRIVATE_SETTINGS(R.string.private_settings, BackupConst.BACKUP_PRIVATE_PREFS, isOnByDefault = false),
    ;

    companion object {
        val defaults: Set<SettingsBackupOption> = entries.filterTo(mutableSetOf()) { option -> option.isOnByDefault }
    }
}

fun Set<SettingsBackupOption>.toBackupFlags(): Int = fold(0) { flags, option -> flags or option.flag }
