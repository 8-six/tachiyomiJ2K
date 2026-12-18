package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The app lock and secure screen rows of Settings > Security and privacy, in J2K's page order. */
object SettingsSecurityItems {
    val useBiometrics =
        SettingsItem(
            key = PreferenceKeys.USE_BIOMETRICS,
            section = SettingsSection.SECURITY,
            titleRes = R.string.lock_with_biometrics,
        )

    val lockAfter =
        SettingsItem(
            key = PreferenceKeys.LOCK_AFTER,
            section = SettingsSection.SECURITY,
            titleRes = R.string.lock_when_idle,
        )

    val secureScreen =
        SettingsItem(
            key = SECURE_SCREEN_KEY,
            section = SettingsSection.SECURITY,
            titleRes = R.string.secure_screen,
        )
}

/** J2K's key; it has no constant in [PreferenceKeys] because J2K wrote it inline too. */
internal const val SECURE_SCREEN_KEY = "secure_screen_v2"

/** J2K's "Lock when idle" choices in minutes: 0 always, -1 never. */
val LOCK_AFTER_MINUTES: List<Int> = listOf(0, 2, 5, 10, 20, 30, 60, 90, 120, -1)
