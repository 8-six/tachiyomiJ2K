package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes

/**
 * Asks for the device's biometric or credential before a lock setting changes, as J2K's `requireAuthentication`
 * does. The app answers it with the system prompt; a device that can't authenticate lets the change through, as
 * J2K does, and anything else that is not a success keeps the setting as it was.
 */
fun interface SettingsAuthenticator {
    /** True once the user passed the prompt titled [titleRes]. */
    suspend fun authenticate(
        @StringRes titleRes: Int,
    ): Boolean
}
