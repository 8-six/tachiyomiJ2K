package eu.kanade.tachiyomi.network

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Request
import okhttp3.dnsoverhttps.DnsOverHttps
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AndroidNetworkHelperTest {
    private val context = RuntimeEnvironment.getApplication()
    private val target = MockWebServer()
    private val config = FakeNetworkConfig()
    private val noChallenge = ChallengeSolver { _, _ -> false }

    @Before
    fun setUp() {
        AndroidCookieJar().removeAll()
        target.start()
    }

    @After
    fun tearDown() {
        target.close()
    }

    @Suppress("DEPRECATION")
    @Test
    fun `client uses the configured timeouts cache and cookie jar`() {
        config.connectTimeoutSeconds = 11
        config.readTimeoutSeconds = 12
        config.callTimeoutSeconds = 13
        config.cacheSizeBytes = 2L * 1024 * 1024
        val helper = AndroidNetworkHelper(context, config, noChallenge)
        val client = helper.client

        assertEquals(11_000, client.connectTimeoutMillis)
        assertEquals(12_000, client.readTimeoutMillis)
        assertEquals(13_000, client.callTimeoutMillis)
        assertNotNull(client.cache)
        assertEquals(2L * 1024 * 1024, client.cache?.maxSize())
        assertSame(helper.cookieJar, client.cookieJar)
        assertSame(client, helper.cloudflareClient)
        client.cache?.close()
    }

    // Keiyoushi's extension library refuses a client without these interceptors, found by their simple names.
    @Test
    fun `client has the interceptors extensions look for by name`() {
        val client = AndroidNetworkHelper(context, config, noChallenge).client
        val names = client.interceptors.map { interceptor -> interceptor.javaClass.simpleName }

        for (required in listOf("UncaughtExceptionInterceptor", "UserAgentInterceptor", "CloudflareInterceptor")) {
            assertTrue(required, required in names)
        }

        assertFalse("BrotliInterceptor" in names)
        assertFalse("IgnoreGzipInterceptor" in names)
        client.cache?.close()
    }

    @Test
    fun `every configured DoH provider is installed and the default keeps the system resolver`() {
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
            val providerConfig = FakeNetworkConfig().apply { dohProvider = provider }
            val client = AndroidNetworkHelper(context, providerConfig, noChallenge).client

            assertTrue("provider $provider did not set DoH", client.dns is DnsOverHttps)
            client.cache?.close()
        }

        val defaultClient = AndroidNetworkHelper(context, FakeNetworkConfig(), noChallenge).client

        assertFalse(defaultClient.dns is DnsOverHttps)
        defaultClient.cache?.close()
    }

    @Test
    fun `default user agent is trimmed and single line`() {
        config.defaultUserAgent = "  Tachi\nAgent  "
        val helper = AndroidNetworkHelper(context, config, noChallenge)

        assertEquals("Tachi Agent", helper.defaultUserAgent)
    }

    @Test
    fun `default user agent drops control and non ascii characters that OkHttp rejects`() {
        config.defaultUserAgent = "Tachi\u0000Agent\u00e9\u007f/1.0"
        val helper = AndroidNetworkHelper(context, config, noChallenge)

        assertEquals("Tachi Agent  /1.0", helper.defaultUserAgent)

        target.enqueue(MockResponse.Builder().body("ok").build())
        helper.client.newCall(Request.Builder().url(target.url("/")).build()).execute().use { response ->
            assertEquals(200, response.code)
        }

        assertEquals("Tachi Agent  /1.0", target.takeRequest().headers["User-Agent"])
        helper.client.cache?.close()
    }

    @Test
    fun `user agent changes are read per request and explicit ones are kept`() {
        config.defaultUserAgent = "TachiTest/1.0"
        val helper = AndroidNetworkHelper(context, config, noChallenge)
        val client = helper.client

        repeat(3) {
            target.enqueue(MockResponse.Builder().body("ok").build())
        }

        client.newCall(Request.Builder().url(target.url("/one")).build()).execute().use { response ->
            assertEquals(200, response.code)
        }

        config.defaultUserAgent = "TachiTest/2.0"
        client.newCall(Request.Builder().url(target.url("/two")).build()).execute().use { response ->
            assertEquals(200, response.code)
        }

        val explicit =
            Request
                .Builder()
                .url(target.url("/three"))
                .header(name = "User-Agent", value = "Custom/1.0")
                .build()

        client.newCall(explicit).execute().use { response ->
            assertEquals(200, response.code)
        }

        assertEquals("TachiTest/1.0", target.takeRequest().headers["User-Agent"])
        assertEquals("TachiTest/2.0", target.takeRequest().headers["User-Agent"])
        assertEquals("Custom/1.0", target.takeRequest().headers["User-Agent"])
        client.cache?.close()
    }
}
