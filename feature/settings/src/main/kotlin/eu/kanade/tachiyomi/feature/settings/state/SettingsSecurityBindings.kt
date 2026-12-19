package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

/** The app lock and secure screen preferences; the app reads the same keys to lock and to set FLAG_SECURE. */
internal class SettingsSecurityBindings(
    preferences: Preferences,
) {
    private val useBiometrics = preferences.useBiometrics()
    private val lockAfter = preferences.lockAfter()
    private val secureScreen = preferences.secureScreen()

    val bound: List<Preference<*>> = listOf(useBiometrics, lockAfter, secureScreen)

    fun load(): SettingsSecurityState =
        SettingsSecurityState(
            isAppLockEnabled = useBiometrics.get(),
            lockAfterMinutes = lockAfter.get(),
            secureScreen = secureScreen.get(),
        )

    fun persist(event: SettingsEvent.Security) {
        when (event) {
            is SettingsEvent.AppLockChanged -> useBiometrics.set(event.isEnabled)
            is SettingsEvent.LockAfterChanged -> lockAfter.set(event.minutes)
            is SettingsEvent.SecureScreenChanged -> secureScreen.set(event.mode)
        }
    }
}
