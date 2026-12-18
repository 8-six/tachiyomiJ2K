package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.feature.settings.state.SettingsDatabaseExporter
import eu.kanade.tachiyomi.feature.settings.state.SettingsExportStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A database exporter for screens that only show the settings: it never exports. */
class IdleDatabaseExporter : SettingsDatabaseExporter {
    override val status: StateFlow<SettingsExportStatus> = MutableStateFlow(SettingsExportStatus.Idle)

    override fun fileName(): String = "tachiyomi_2026-12-18_10-30.db"

    override fun export(uri: String) = Unit

    override fun clearResult() = Unit
}
