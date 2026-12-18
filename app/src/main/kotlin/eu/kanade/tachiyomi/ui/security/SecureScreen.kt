package eu.kanade.tachiyomi.ui.security

import android.view.Window
import android.view.WindowManager
import eu.kanade.tachiyomi.core.preferences.PreferenceValues

/** J2K's `secure_screen_v2`: always, only while incognito mode is on, or never. */
fun PreferenceValues.SecureScreenMode.isSecure(isIncognito: Boolean): Boolean =
    when (this) {
        PreferenceValues.SecureScreenMode.ALWAYS -> true
        PreferenceValues.SecureScreenMode.INCOGNITO -> isIncognito
        PreferenceValues.SecureScreenMode.NEVER -> false
    }

/** FLAG_SECURE hides the window from recents thumbnails and blocks screenshots and screen recording. */
fun Window.setSecure(isSecure: Boolean) {
    if (isSecure) {
        addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
        clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
