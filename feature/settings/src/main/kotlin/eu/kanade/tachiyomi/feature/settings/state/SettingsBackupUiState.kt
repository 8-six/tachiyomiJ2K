package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.backup.BackupRestoreCheck

/** The manual backup and restore of the Backup and restore page: its dialogs and the running job. */
@Immutable
data class SettingsBackupUiState(
    /** The create dialog's ticked options; null while it is closed. */
    val createOptions: Set<SettingsBackupOption>? = null,
    /** The picked backup file while the restore dialog asks what to restore. */
    val restoreUri: String? = null,
    val restoreOptions: Set<SettingsRestoreOption> = SettingsRestoreOption.entries.toSet(),
    /** The picked file's missing sources and logged out trackers, listed in the restore dialog. */
    val restoreCheck: BackupRestoreCheck = BackupRestoreCheck(),
    /** A picked file J2K would refuse ([SettingsRestoreCheck.Empty] or [SettingsRestoreCheck.Invalid]). */
    val rejectedRestore: SettingsRestoreCheck? = null,
    val status: SettingsBackupStatus = SettingsBackupStatus.Idle,
    /** A start refused because a backup or restore already runs, as J2K's toast. */
    val isBusyMessageVisible: Boolean = false,
)
