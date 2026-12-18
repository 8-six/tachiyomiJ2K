package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.backup.BackupConst
import eu.kanade.tachiyomi.feature.settings.R

/** J2K's "What do you want to restore?" list, in its order; all on by default and at least one needed. */
enum class SettingsRestoreOption(
    @param:StringRes val titleRes: Int,
    val flag: Int,
) {
    LIBRARY_ENTRIES(R.string.library_entries, BackupConst.RESTORE_LIBRARY),
    CATEGORIES(R.string.categories, BackupConst.RESTORE_CATEGORY),
    APP_SETTINGS(R.string.app_settings, BackupConst.RESTORE_APP_PREFS),
    EXTENSION_REPOS(R.string.extension_repos, BackupConst.RESTORE_EXTENSION_REPOS),
    SOURCE_SETTINGS(R.string.source_settings, BackupConst.RESTORE_SOURCE_PREFS),
}

fun Set<SettingsRestoreOption>.toRestoreFlags(): Int = fold(0) { flags, option -> flags or option.flag }
