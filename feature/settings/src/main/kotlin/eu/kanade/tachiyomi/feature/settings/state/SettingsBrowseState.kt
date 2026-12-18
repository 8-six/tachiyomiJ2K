package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** J2K's `auto_update_extensions`: 0 over any network, 1 over Wi-Fi only, 2 never. */
const val AUTO_UPDATE_EXTENSIONS_WIFI = 1

/** The Browse page beside the installer. `SettingsBrowseState()` holds J2K's defaults. */
@Immutable
data class SettingsBrowseState(
    val toggles: Map<SettingsBrowseToggle, Boolean> =
        SettingsBrowseToggle.entries.associateWith { toggle -> toggle.isOnByDefault },
    val autoUpdateExtensions: Int = AUTO_UPDATE_EXTENSIONS_WIFI,
    // J2K shows "Clear history" only while there is a recent search to clear.
    val hasSearchHistory: Boolean = false,
)

fun SettingsBrowseState.isOn(toggle: SettingsBrowseToggle): Boolean = toggles[toggle] ?: toggle.isOnByDefault

internal fun SettingsBrowseState.reduce(event: SettingsEvent.BrowseRow): SettingsBrowseState =
    when (event) {
        is SettingsEvent.BrowseToggleChanged -> copy(toggles = toggles + (event.toggle to event.isEnabled))
        is SettingsEvent.AutoUpdateExtensionsChanged -> copy(autoUpdateExtensions = event.value)
        SettingsEvent.SearchHistoryCleared -> copy(hasSearchHistory = false)
    }
