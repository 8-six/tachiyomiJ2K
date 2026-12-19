package eu.kanade.tachiyomi.feature.settings.state

/** What the user does with manual backups and the database export; automatic backups are [SettingsEvent]s. */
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

    /** The Export database row and its file creator; [SettingsDatabaseExporter] runs the export. */
    sealed interface Export : SettingsBackupAction

    /** The Export database row; the page then opens the system file creator unless an export runs. */
    data object ExportRequested : Export

    /** The file creator's answer for the export; null when the user backed out. */
    data class ExportDocumentChosen(
        val uri: String?,
    ) : Export

    data object ExportResultShown : Export
}
