package eu.kanade.tachiyomi.data.network

import android.content.Context
import android.content.SharedPreferences
import eu.kanade.tachiyomi.network.NetworkConfig
import eu.kanade.tachiyomi.network.NetworkHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PreferencesNetworkConfigTest {
    private val preferences: SharedPreferences =
        RuntimeEnvironment.getApplication().getSharedPreferences("network-config-test", Context.MODE_PRIVATE)

    private fun config() = PreferencesNetworkConfig(preferences)

    @Test
    fun `defaults match the J2K network settings`() {
        val config = config()

        assertEquals(-1, config.dohProvider)
        assertEquals(NetworkHelper.DEFAULT_USER_AGENT, config.defaultUserAgent)
        assertFalse(config.isFlareSolverrEnabled)
        assertEquals("http://localhost:8191", config.flareSolverrUrl)
        assertEquals(60, config.flareSolverrTimeoutSeconds)
    }

    @Test
    fun `saved FlareSolverr preferences are read on every access`() {
        val config = config()

        preferences
            .edit()
            .putBoolean(PreferencesNetworkConfig.FLARESOLVERR_ENABLED_KEY, true)
            .putString(PreferencesNetworkConfig.FLARESOLVERR_URL_KEY, "http://192.168.1.10:8191")
            .putInt(PreferencesNetworkConfig.FLARESOLVERR_TIMEOUT_KEY, 90)
            .commit()

        assertTrue(config.isFlareSolverrEnabled)
        assertEquals("http://192.168.1.10:8191", config.flareSolverrUrl)
        assertEquals(90, config.flareSolverrTimeoutSeconds)

        preferences
            .edit()
            .putBoolean(PreferencesNetworkConfig.FLARESOLVERR_ENABLED_KEY, false)
            .putString(PreferencesNetworkConfig.FLARESOLVERR_URL_KEY, "")
            .putInt(PreferencesNetworkConfig.FLARESOLVERR_TIMEOUT_KEY, 30)
            .commit()

        assertFalse(config.isFlareSolverrEnabled)
        assertEquals("", config.flareSolverrUrl)
        assertEquals(30, config.flareSolverrTimeoutSeconds)
    }

    @Test
    fun `a non positive timeout falls back to the default`() {
        preferences
            .edit()
            .putInt(PreferencesNetworkConfig.FLARESOLVERR_TIMEOUT_KEY, 0)
            .commit()

        assertEquals(NetworkConfig.DEFAULT_FLARESOLVERR_TIMEOUT_SECONDS, config().flareSolverrTimeoutSeconds)
    }
}
