package eu.kanade.tachiyomi.ui.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * J2K's `SecureActivityDelegate` lock rules, without Android, for one process. The app starts armed, as J2K did.
 * Going to the background arms it again unless "Lock when idle" is Never; coming back asks for an unlock only
 * when `lock_after` minutes have passed since the app was last open. [lockedState] covers the UI, which stays
 * composed under the cover so the screen the user was on is still there after the unlock.
 */
class AppLockMachine(
    private val clock: () -> Long,
) {
    private val locked = MutableStateFlow(false)
    private var isArmed = true

    /** True while the unlock prompt is up; the prompt itself sends the app to the background on some devices. */
    var isAuthenticating: Boolean = false
        private set

    val lockedState: StateFlow<Boolean> = locked.asStateFlow()

    /** Returns true when the caller should show the unlock prompt now. */
    fun onForeground(settings: AppLockSettings): Boolean {
        val isDue =
            settings.lockAfterMinutes <= 0 ||
                clock() >= settings.lastUnlockMillis + settings.lockAfterMinutes * MILLIS_PER_MINUTE
        val isLockNeeded = settings.isEnabled && isArmed && isDue

        locked.value = isLockNeeded

        return isLockNeeded && !isAuthenticating
    }

    /**
     * Returns the time to store as `last_unlock` when the app leaves while unlocked, so "Lock when idle" counts
     * from when the user left rather than from the unlock, or null to keep the stored one.
     */
    fun onBackground(settings: AppLockSettings): Long? {
        if (isAuthenticating) return null

        if (settings.lockAfterMinutes >= 0) isArmed = true

        return if (settings.isEnabled && !locked.value) clock() else null
    }

    fun onPromptShown() {
        isAuthenticating = true
    }

    /** Returns the time to store as `last_unlock`. */
    fun onUnlocked(): Long {
        isAuthenticating = false
        isArmed = false
        locked.value = false

        return clock()
    }

    /** The prompt failed or was dismissed; the cover stays until the next prompt succeeds. */
    fun onPromptFailed() {
        isAuthenticating = false
    }

    /** The lock was turned off or the device lost its screen lock, so nothing can unlock the app. */
    fun release() {
        isAuthenticating = false
        locked.value = false
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
