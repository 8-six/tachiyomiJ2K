package eu.kanade.tachiyomi.feature.settings

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseViewModel
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedViewModel
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupViewModel
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel

@ContributesTo(AppScope::class)
interface SettingsGraph {
    val settingsViewModel: SettingsViewModel

    val settingsBackupViewModel: SettingsBackupViewModel

    val settingsAdvancedViewModel: SettingsAdvancedViewModel

    val clearDatabaseViewModel: ClearDatabaseViewModel
}
