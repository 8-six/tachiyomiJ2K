package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** J2K's `auto_update_extensions`: 0 over any network, 1 over Wi-Fi only, 2 never. */
const val AUTO_UPDATE_EXTENSIONS_WIFI = 1

/** The Browse page beside the installer. `SettingsBrowseState()` holds J2K's defaults. */
@Immutable
data class SettingsBrowseState(
    val toggles: Map<SettingsBrowseToggle, Boolean> =
        SettingsBrowseToggle.entries.associateWith { toggle -> toggle.isOnByDefault },
    val choices: Map<SettingsBrowseChoice, Int> =
        SettingsBrowseChoice.entries.associateWith { choice -> choice.default },
    val autoUpdateExtensions: Int = AUTO_UPDATE_EXTENSIONS_WIFI,
    // J2K shows "Clear history" only while there is a recent search to clear.
    val hasSearchHistory: Boolean = false,
    // J2K shows "Skip pre-migration" once a migration source list was saved or the option is on.
    val hasSavedMigrationSources: Boolean = false,
    val migrationSourcesUndo: SettingsMigrationSourcesUndo? = null,
)

fun SettingsBrowseState.isOn(toggle: SettingsBrowseToggle): Boolean = toggles[toggle] ?: toggle.isOnByDefault

fun SettingsBrowseState.value(choice: SettingsBrowseChoice): Int = choices[choice] ?: choice.default

val SettingsBrowseState.isSkipPreMigrationVisible: Boolean
    get() = isOn(SettingsBrowseToggle.SKIP_PRE_MIGRATION) || hasSavedMigrationSources

internal fun SettingsBrowseState.reduce(event: SettingsEvent.BrowseRow): SettingsBrowseState =
    when (event) {
        is SettingsEvent.BrowseToggleChanged -> copy(toggles = toggles + (event.toggle to event.isEnabled))
        is SettingsEvent.AutoUpdateExtensionsChanged -> copy(autoUpdateExtensions = event.value)
        is SettingsEvent.BrowseChoiceChanged -> copy(choices = choices + (event.choice to event.value))
        SettingsEvent.SearchHistoryCleared -> copy(hasSearchHistory = false)
        is SettingsEvent.MigrationSourcesMatched -> withMatchedMigrationSources(event.previous)
        is SettingsEvent.MigrationSourcesUndo -> withUndoneMigrationSources(event.id)
        is SettingsEvent.MigrationSourcesNoticeDismissed -> withDismissedMigrationSources(event.id)
        SettingsEvent.MatchPinnedSourcesRequested -> this
        SettingsEvent.MatchEnabledSourcesRequested -> this
    }

private fun SettingsBrowseState.withMatchedMigrationSources(previous: String): SettingsBrowseState =
    copy(
        hasSavedMigrationSources = true,
        migrationSourcesUndo =
            SettingsMigrationSourcesUndo(
                id = (migrationSourcesUndo?.id ?: 0L) + 1L,
                previous = previous,
            ),
    )

private fun SettingsBrowseState.withUndoneMigrationSources(id: Long): SettingsBrowseState =
    copy(
        hasSavedMigrationSources = true,
        migrationSourcesUndo = migrationSourcesUndo?.takeUnless { it.id == id },
    )

private fun SettingsBrowseState.withDismissedMigrationSources(id: Long): SettingsBrowseState =
    copy(migrationSourcesUndo = migrationSourcesUndo?.takeUnless { it.id == id })
