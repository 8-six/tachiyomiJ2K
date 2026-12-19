package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.backup.BackupRestoreCheck

/** What J2K's `BackupFileValidator` found in the picked file before its restore dialog. */
@Immutable
sealed interface SettingsRestoreCheck {
    /** The file can be restored; [check] lists the missing sources and logged out trackers. */
    data class Ready(
        val check: BackupRestoreCheck,
    ) : SettingsRestoreCheck

    /** J2K refuses a backup with no library entries. */
    data object Empty : SettingsRestoreCheck

    /** The file is not a backup; [message] is the error's own text, which may be empty. */
    data class Invalid(
        val message: String,
    ) : SettingsRestoreCheck
}
