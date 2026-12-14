package eu.kanade.tachiyomi.network

import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DohProvidersTest {
    @Test
    fun `every configured provider installs a DNS over HTTPS resolver`() {
        val providers =
            listOf(
                PREF_DOH_CLOUDFLARE,
                PREF_DOH_GOOGLE,
                PREF_DOH_ADGUARD,
                PREF_DOH_QUAD9,
                PREF_DOH_ALIDNS,
                PREF_DOH_DNSPOD,
                PREF_DOH_360,
                PREF_DOH_QUAD101,
            )

        for (provider in providers) {
            val builder = OkHttpClient.Builder()

            builder.applyDohProvider(provider)

            val client = builder.build()

            assertTrue(client.dns is DnsOverHttps, "provider $provider did not set DoH")
        }
    }

    @Test
    fun `an unset provider keeps the system resolver`() {
        val builder = OkHttpClient.Builder()

        builder.applyDohProvider(-1)

        val client = builder.build()

        assertFalse(client.dns is DnsOverHttps)
    }
}
