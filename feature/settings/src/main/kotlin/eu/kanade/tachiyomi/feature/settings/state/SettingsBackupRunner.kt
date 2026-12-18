package eu.kanade.tachiyomi.feature.settings.state

import kotlinx.coroutines.flow.StateFlow

/** Runs manual backups and restores outside the page, with a notification, as J2K's backup jobs did. */
interface SettingsBackupRunner {
    val status: StateFlow<SettingsBackupStatus>

    /** The name the system file creator suggests, such as `eu.kanade.tachiyomi_2026-12-18_10-30.tachibk`. */
    fun fileName(): String

    /** Writes a backup with [flags] (`BackupConst.BACKUP_*`) to the document at [uri]. */
    fun create(
        uri: String,
        flags: Int,
    )

    /** Reads the backup at [uri] without restoring it, for the restore dialog's missing sources and trackers. */
    suspend fun check(uri: String): SettingsRestoreCheck

    /** Restores the backup at [uri] with [flags] (`BackupConst.RESTORE_*`). */
    fun restore(
        uri: String,
        flags: Int,
    )

    /** Forgets a finished result once the user has read it. */
    fun clearResult()
}
