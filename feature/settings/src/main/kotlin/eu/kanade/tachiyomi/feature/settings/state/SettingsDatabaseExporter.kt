package eu.kanade.tachiyomi.feature.settings.state

import kotlinx.coroutines.flow.StateFlow

/** Runs J2K's Export database outside the page, so leaving it does not stop the copy. One export at a time. */
interface SettingsDatabaseExporter {
    val status: StateFlow<SettingsExportStatus>

    /** The name the system file creator suggests, such as `tachiyomi_2026-12-18_10-30.db`. */
    fun fileName(): String

    /** Writes a copy of the library database to the document at [uri]; ignored while an export runs. */
    fun export(uri: String)

    /** Forgets a finished result once the page has shown it. */
    fun clearResult()
}
