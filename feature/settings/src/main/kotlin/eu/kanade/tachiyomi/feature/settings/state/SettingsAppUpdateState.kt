package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** J2K's `should_auto_update`: 0 over any network, 1 over Wi-Fi only, 2 never. */
const val APP_AUTO_UPDATE_WIFI = 1

/**
 * The Auto-updates rows of the General page. They only store J2K's preferences; the updater reads them.
 * `SettingsAppUpdateState()` holds J2K's defaults.
 */
@Immutable
data class SettingsAppUpdateState(
    val autoUpdate: Int = APP_AUTO_UPDATE_WIFI,
    val isNightlyChecked: Boolean = true,
    val isBetaChecked: Boolean = false,
    /** J2K warns before it enrolls into betas, which this app never ships as its own build. */
    val isBetaWarningVisible: Boolean = false,
)

internal fun SettingsAppUpdateState.reduce(event: SettingsEvent.AppUpdate): SettingsAppUpdateState =
    when (event) {
        is SettingsEvent.AppAutoUpdateChanged -> copy(autoUpdate = event.value)
        is SettingsEvent.NightlyChanged -> copy(isNightlyChecked = event.isEnabled)
        is SettingsEvent.BetaChanged -> copy(isBetaChecked = event.isEnabled, isBetaWarningVisible = false)
        SettingsEvent.BetaWarningRequested -> copy(isBetaWarningVisible = true)
        SettingsEvent.BetaWarningDismissed -> copy(isBetaWarningVisible = false)
    }
