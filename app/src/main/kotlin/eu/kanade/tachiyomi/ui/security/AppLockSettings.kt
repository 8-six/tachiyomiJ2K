package eu.kanade.tachiyomi.ui.security

/**
 * The app lock preferences at one moment: `use_biometrics`, `lock_after` in minutes (0 always, -1 never) and
 * `last_unlock`, the last time the app was open and unlocked, in epoch milliseconds.
 */
data class AppLockSettings(
    val isEnabled: Boolean,
    val lockAfterMinutes: Int,
    val lastUnlockMillis: Long,
)
