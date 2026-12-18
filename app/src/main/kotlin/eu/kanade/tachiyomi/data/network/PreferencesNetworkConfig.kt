package eu.kanade.tachiyomi.data.network

import android.content.SharedPreferences
import eu.kanade.tachiyomi.network.NetworkConfig
import eu.kanade.tachiyomi.network.NetworkHelper

/**
 * Network settings stored under the J2K keys, so an existing preference keeps its value. Getters read
 * [preferences] on every request, matching J2K, so a settings change applies without rebuilding the client. The
 * DNS-over-HTTPS provider is the exception: OkHttp takes it when the client is built, so it applies after a restart.
 */
class PreferencesNetworkConfig(
    private val preferences: SharedPreferences,
) : NetworkConfig {
    override val dohProvider: Int
        get() = preferences.getInt(DOH_PROVIDER_KEY, NO_DOH_PROVIDER)

    // A blank override would send an empty header, so it falls back to the default like a reset.
    override val defaultUserAgent: String
        get() =
            preferences
                .getString(USER_AGENT_KEY, null)
                ?.takeIf { it.isNotBlank() }
                ?: NetworkHelper.DEFAULT_USER_AGENT

    companion object {
        const val DOH_PROVIDER_KEY = "doh_provider"
        const val USER_AGENT_KEY = "default_user_agent"
    }
}

private const val NO_DOH_PROVIDER = -1
