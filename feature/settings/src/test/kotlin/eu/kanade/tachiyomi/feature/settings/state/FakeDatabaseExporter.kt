package eu.kanade.tachiyomi.feature.settings.state

import kotlinx.coroutines.flow.MutableStateFlow

/** Records where the page asked to export the database. */
internal class FakeDatabaseExporter : SettingsDatabaseExporter {
    override val status = MutableStateFlow<SettingsExportStatus>(SettingsExportStatus.Idle)
    val exported = mutableListOf<String>()

    override fun fileName(): String = "tachiyomi_2026-12-18_10-30.db"

    override fun export(uri: String) {
        exported += uri
    }

    override fun clearResult() {
        status.value = SettingsExportStatus.Idle
    }
}
