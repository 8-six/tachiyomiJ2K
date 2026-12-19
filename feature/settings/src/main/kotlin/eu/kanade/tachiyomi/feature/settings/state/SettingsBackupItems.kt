package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The rows of Settings > Backup and restore, in J2K's page order and with J2K's keys. */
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

    val all: List<SettingsItem> = listOf(create, restore, exportDatabase, interval, location, slots)

    /** Rows that run an action instead of holding a value. */
    val actionKeys: Set<String> = setOf(create.key, restore.key, exportDatabase.key, location.key)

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
