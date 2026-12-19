package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.PreferenceValues

/** The app lock and secure screen rows. `SettingsSecurityState()` holds J2K's defaults. */
data class SettingsSecurityState(
    val isAppLockEnabled: Boolean = false,
    val lockAfterMinutes: Int = 0,
    val secureScreen: PreferenceValues.SecureScreenMode = PreferenceValues.SecureScreenMode.INCOGNITO,
)

internal fun SettingsSecurityState.reduce(event: SettingsEvent.Security): SettingsSecurityState =
    when (event) {
        is SettingsEvent.AppLockChanged -> copy(isAppLockEnabled = event.isEnabled)
        is SettingsEvent.LockAfterChanged -> copy(lockAfterMinutes = event.minutes)
        is SettingsEvent.SecureScreenChanged -> copy(secureScreen = event.mode)
    }
