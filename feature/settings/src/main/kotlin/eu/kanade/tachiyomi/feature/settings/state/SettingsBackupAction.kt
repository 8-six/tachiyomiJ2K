package eu.kanade.tachiyomi.feature.settings.state

/** What the user does with manual backups; the automatic backup rows are [SettingsEvent.Backup]. */
sealed interface SettingsBackupAction {
    data object CreateRequested : SettingsBackupAction

    data class CreateOptionChanged(
        val option: SettingsBackupOption,
        val isChecked: Boolean,
    ) : SettingsBackupAction

    /** The dialog closed with Create; the page now opens the system file creator. */
    data object CreateConfirmed : SettingsBackupAction

    /** The file creator's answer; null when the user backed out. */
    data class CreateDocumentChosen(
        val uri: String?,
    ) : SettingsBackupAction

    data object RestoreRequested : SettingsBackupAction

    /** The file picker's answer; null when the user backed out. */
    data class RestoreFileChosen(
        val uri: String?,
    ) : SettingsBackupAction

    data class RestoreOptionChanged(
        val option: SettingsRestoreOption,
        val isChecked: Boolean,
    ) : SettingsBackupAction

    data object RestoreConfirmed : SettingsBackupAction

    data object DialogDismissed : SettingsBackupAction

    data object ResultDismissed : SettingsBackupAction

    data object BusyMessageShown : SettingsBackupAction
}
