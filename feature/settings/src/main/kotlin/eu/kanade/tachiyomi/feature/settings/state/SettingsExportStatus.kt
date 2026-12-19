package eu.kanade.tachiyomi.feature.settings.state

/** Where the last database export stands. The app keeps it, so it outlives the page. */
sealed interface SettingsExportStatus {
    data object Idle : SettingsExportStatus

    data object Exporting : SettingsExportStatus

    data object Exported : SettingsExportStatus

    /** [message] says what failed, in the error's own words. */
    data class Failed(
        val message: String,
    ) : SettingsExportStatus
}
