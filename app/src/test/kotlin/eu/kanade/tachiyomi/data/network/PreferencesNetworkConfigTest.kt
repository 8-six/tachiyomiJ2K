package eu.kanade.tachiyomi.data.network

import android.content.Context
import android.content.SharedPreferences
import eu.kanade.tachiyomi.network.AndroidNetworkHelper
import eu.kanade.tachiyomi.network.ChallengeSolver
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.PREF_DOH_QUAD9
import okhttp3.Dns
import org.junit.Assert.assertEquals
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
    }

    @Test
    fun `the saved DoH provider and user agent reach the network config`() {
        val config = config()

        preferences
            .edit()
            .putInt(PreferencesNetworkConfig.DOH_PROVIDER_KEY, PREF_DOH_QUAD9)
            .putString(PreferencesNetworkConfig.USER_AGENT_KEY, "Tachi/1.0")
            .commit()

        assertEquals(PREF_DOH_QUAD9, config.dohProvider)
        assertEquals("Tachi/1.0", config.defaultUserAgent)

        preferences
            .edit()
            .remove(PreferencesNetworkConfig.DOH_PROVIDER_KEY)
            .putString(PreferencesNetworkConfig.USER_AGENT_KEY, "  ")
            .commit()

        assertEquals(-1, config.dohProvider)
        assertEquals(NetworkHelper.DEFAULT_USER_AGENT, config.defaultUserAgent)
    }

    @Test
    fun `the network client uses the saved DoH provider and user agent`() {
        preferences
            .edit()
            .putInt(PreferencesNetworkConfig.DOH_PROVIDER_KEY, PREF_DOH_QUAD9)
            .putString(PreferencesNetworkConfig.USER_AGENT_KEY, "Tachi/2.0")
            .commit()
        val helper =
            AndroidNetworkHelper(
                context = RuntimeEnvironment.getApplication(),
                config = config(),
                challengeSolver = ChallengeSolver { _, _ -> false },
            )
        val client = helper.client

        // The DoH resolver replaces the system one; core:network checks each provider's resolver.
        assertTrue(client.dns !== Dns.SYSTEM)
        assertEquals("Tachi/2.0", helper.defaultUserAgent)
        client.cache?.close()
    }
}
