package eu.kanade.tachiyomi.data.network

import android.content.SharedPreferences
import eu.kanade.tachiyomi.network.NetworkConfig

/**
 * Network settings stored under the J2K keys, so an existing preference keeps its value. Getters read
 * [preferences] on every request, matching J2K, so a settings change applies without rebuilding the client.
 */
class PreferencesNetworkConfig(
    private val preferences: SharedPreferences,
) : NetworkConfig {
    override val isFlareSolverrEnabled: Boolean
        get() = preferences.getBoolean(FLARESOLVERR_ENABLED_KEY, false)

    override val flareSolverrUrl: String
        get() = preferences.getString(FLARESOLVERR_URL_KEY, null) ?: NetworkConfig.DEFAULT_FLARESOLVERR_URL

    override val flareSolverrTimeoutSeconds: Int
        get() =
            preferences
                .getInt(FLARESOLVERR_TIMEOUT_KEY, NetworkConfig.DEFAULT_FLARESOLVERR_TIMEOUT_SECONDS)
                .takeIf { it > 0 }
                ?: NetworkConfig.DEFAULT_FLARESOLVERR_TIMEOUT_SECONDS

    companion object {
        const val FLARESOLVERR_ENABLED_KEY = "flaresolverr_enabled"
        const val FLARESOLVERR_URL_KEY = "flaresolverr_url"
        const val FLARESOLVERR_TIMEOUT_KEY = "flaresolverr_timeout"
    }
}
