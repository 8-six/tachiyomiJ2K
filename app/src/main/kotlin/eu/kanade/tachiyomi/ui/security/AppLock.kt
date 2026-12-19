package eu.kanade.tachiyomi.ui.security

import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart

/**
 * The app lock and secure screen of the process: [AppLockMachine] fed from J2K's `use_biometrics`, `lock_after`
 * and `last_unlock`, and the FLAG_SECURE decision from `secure_screen_v2` and incognito mode.
 */
class AppLock(
    private val preferences: Preferences,
    clock: () -> Long,
) {
    private val machine = AppLockMachine(clock)

    val lockedState: StateFlow<Boolean> = machine.lockedState

    /** Emits whether the window must be secure now and on every change of either preference. */
    val secureScreenState: Flow<Boolean> =
        combine(
            preferences.secureScreen().changes().onStart { emit(preferences.secureScreen().get()) },
            preferences.incognitoMode().changes().onStart { emit(preferences.incognitoMode().get()) },
        ) { mode, isIncognito -> mode.isSecure(isIncognito) }
            .distinctUntilChanged()

    /**
     * Returns true when the unlock prompt should show. A device that lost its screen lock turns the lock off, as
     * J2K does, since nothing could unlock the app any more.
     */
    fun onForeground(canAuthenticate: Boolean): Boolean {
        val settings = settings()

        if (settings.isEnabled && !canAuthenticate) {
            preferences.useBiometrics().set(false)
            machine.release()

            return false
        }

        return machine.onForeground(settings)
    }

    fun onBackground() {
        machine.onBackground(settings())?.let { now -> preferences.lastUnlock().set(now) }
    }

    fun onPromptShown() {
        machine.onPromptShown()
    }

    fun onUnlocked() {
        preferences.lastUnlock().set(machine.onUnlocked())
    }

    fun onPromptFailed() {
        machine.onPromptFailed()
    }

    private fun settings() =
        AppLockSettings(
            isEnabled = preferences.useBiometrics().get(),
            lockAfterMinutes = preferences.lockAfter().get(),
            lastUnlockMillis = preferences.lastUnlock().get(),
        )
}
