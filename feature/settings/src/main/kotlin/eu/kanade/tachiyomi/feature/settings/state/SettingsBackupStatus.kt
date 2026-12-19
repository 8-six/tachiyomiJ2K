package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.backup.BackupRestoreReport

/** Where the last manual backup or restore stands. The app keeps it, so it outlives the page. */
@Immutable
sealed interface SettingsBackupStatus {
    data object Idle : SettingsBackupStatus

    data object Creating : SettingsBackupStatus

    data object Restoring : SettingsBackupStatus

    data object Created : SettingsBackupStatus

    data class Restored(
        val report: BackupRestoreReport,
    ) : SettingsBackupStatus

    /** [message] is the error's own text, which may be empty. */
    data class Failed(
        val isRestore: Boolean,
        val message: String,
    ) : SettingsBackupStatus
}

val SettingsBackupStatus.isRunning: Boolean
    get() = this == SettingsBackupStatus.Creating || this == SettingsBackupStatus.Restoring
