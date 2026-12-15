@file:Suppress("MultilineRawStringIndentation") // JSON fixtures keep their shape.

package eu.kanade.tachiyomi.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Cookie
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
    private val flare = MockWebServer()
    private val config = FakeNetworkConfig()
    private val noChallenge = ChallengeSolver { _, _ -> false }

    @Before
    fun setUp() {
        AndroidCookieJar().removeAll()
        target.start()
        flare.start()
    }

    @After
    fun tearDown() {
        target.close()
        flare.close()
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
    fun `a flare solverr user agent that is not a valid header value falls back to the built-in solver`() {
        config.isFlareSolverrEnabled = true
        config.flareSolverrUrl = flare.url("/").toString()
        val jar = AndroidCookieJar()
        val solver =
            ChallengeSolver { request, _ ->
                jar.saveFromResponse(
                    request.url,
                    listOf(
                        Cookie
                            .Builder()
                            .name("cf_clearance")
                            .value("builtin")
                            .domain(request.url.host)
                            .path("/")
                            .build(),
                    ),
                )
                true
            }

        val helper = AndroidNetworkHelper(context, config, solver)
        val targetHost = target.url("/").host
        val challenge =
            MockResponse
                .Builder()
                .code(403)
                .setHeader(name = "Server", value = "cloudflare")
                .body("""<div id="challenge-error-title">challenge</div>""")
                .build()

        target.enqueue(challenge)
        target.enqueue(MockResponse.Builder().body("ok").build())
        target.enqueue(MockResponse.Builder().body("again").build())
        val solution =
            """
            {"status":"ok","solution":{"userAgent":"Bad\u0000Agent","cookies":[
              {"name":"cf_clearance","value":"fresh","domain":"$targetHost","path":"/"}]}}
            """.trimIndent()

        flare.enqueue(MockResponse.Builder().body(solution).build())

        repeat(2) { index ->
            helper.client.newCall(Request.Builder().url(target.url("/page$index")).build()).execute().use { response ->
                assertEquals(200, response.code)
            }
        }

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

    @Test
    fun `flare solverr solves a challenge and retries with the solved user agent and cookie`() {
        config.defaultUserAgent = "TachiTest/1.0"
        config.isFlareSolverrEnabled = true
        config.flareSolverrUrl = flare.url("/").toString()
        config.flareSolverrTimeoutSeconds = 30
        val helper = AndroidNetworkHelper(context, config, noChallenge)
        val targetHost = target.url("/").host
        val session =
            Cookie
                .Builder()
                .name("session")
                .value("s1")
                .domain(targetHost)
                .path("/")
                .build()

        helper.cookieJar.saveFromResponse(target.url("/"), listOf(session))
        target.enqueue(
            MockResponse
                .Builder()
                .code(403)
                .setHeader(name = "Server", value = "cloudflare")
                .body("""<div id="challenge-error-title">challenge</div>""")
                .build(),
        )
        target.enqueue(MockResponse.Builder().body("ok").build())
        flare.enqueue(MockResponse.Builder().body(flareSolution(targetHost)).build())

        helper.client.newCall(Request.Builder().url(target.url("/page")).build()).execute().use { response ->
            assertEquals(200, response.code)
            assertEquals("ok", response.body.string())
        }

        val firstTargetRequest = target.takeRequest()
        val retriedTargetRequest = target.takeRequest()
        val flareRequest = flare.takeRequest()

        assertEquals("TachiTest/1.0", firstTargetRequest.headers["User-Agent"])
        assertTrue(firstTargetRequest.headers["Cookie"].orEmpty().contains("session=s1"))
        assertEquals("Mozilla/5.0 Flare", retriedTargetRequest.headers["User-Agent"])
        assertTrue(retriedTargetRequest.headers["Cookie"].orEmpty().contains("cf_clearance=fresh"))
        assertEquals("/v1", flareRequest.url.encodedPath)
        val flareJson = Json.parseToJsonElement(requireNotNull(flareRequest.body).utf8()).jsonObject
        val sentCookies = flareJson.getValue("cookies").jsonArray
        val sentNames =
            sentCookies.map { cookie ->
                cookie.jsonObject
                    .getValue("name")
                    .jsonPrimitive
                    .content
            }

        assertTrue(sentNames.contains("session"))
        assertFalse(sentNames.contains("cf_clearance"))
        val savedNames = helper.cookieJar.get(target.url("/")).map { it.name }

        assertTrue(savedNames.contains("cf_clearance"))
        assertFalse(savedNames.contains("leak"))
        helper.client.cache?.close()
    }

    @Test
    fun `flare solverr settings are read per request`() {
        val helper = AndroidNetworkHelper(context, config, noChallenge)

        target.enqueue(MockResponse.Builder().body("first").build())
        helper.client.newCall(Request.Builder().url(target.url("/one")).build()).execute().use { response ->
            assertEquals(200, response.code)
        }

        config.isFlareSolverrEnabled = true
        config.flareSolverrUrl = flare.url("/").toString()
        val targetHost = target.url("/").host

        target.enqueue(
            MockResponse
                .Builder()
                .code(403)
                .setHeader(name = "Server", value = "cloudflare")
                .body("""<div id="challenge-error-title">challenge</div>""")
                .build(),
        )
        target.enqueue(MockResponse.Builder().body("second").build())
        flare.enqueue(MockResponse.Builder().body(flareSolution(targetHost)).build())

        helper.client.newCall(Request.Builder().url(target.url("/two")).build()).execute().use { response ->
            assertEquals(200, response.code)
            assertEquals("second", response.body.string())
        }

        assertEquals(1, flare.requestCount)
        assertEquals(3, target.requestCount)
        helper.client.cache?.close()
    }

    @Test
    fun `a blank flare solverr URL falls back to the built-in solver`() {
        config.isFlareSolverrEnabled = true
        config.flareSolverrUrl = "   "
        val solverCalls = mutableListOf<String>()
        val jar = AndroidCookieJar()
        val solver =
            ChallengeSolver { request, _ ->
                solverCalls += request.url.toString()
                jar.saveFromResponse(
                    request.url,
                    listOf(
                        Cookie
                            .Builder()
                            .name("cf_clearance")
                            .value("builtin")
                            .domain(request.url.host)
                            .path("/")
                            .build(),
                    ),
                )
                true
            }

        val helper = AndroidNetworkHelper(context, config, solver)

        target.enqueue(
            MockResponse
                .Builder()
                .code(403)
                .setHeader(name = "Server", value = "cloudflare")
                .body("""<div id="challenge-error-title">challenge</div>""")
                .build(),
        )
        target.enqueue(MockResponse.Builder().body("ok").build())

        helper.client.newCall(Request.Builder().url(target.url("/page")).build()).execute().use { response ->
            assertEquals(200, response.code)
        }

        assertEquals(listOf(target.url("/page").toString()), solverCalls)
        assertEquals(0, flare.requestCount)
        helper.client.cache?.close()
    }

    @Test
    fun `flare solverr failure leaves the response to the built-in solver`() {
        config.isFlareSolverrEnabled = true
        config.flareSolverrUrl = "not a url"
        val solverCalls = mutableListOf<String>()
        val jar = AndroidCookieJar()
        val solver =
            ChallengeSolver { request, _ ->
                solverCalls += request.url.toString()
                jar.saveFromResponse(
                    request.url,
                    listOf(
                        Cookie
                            .Builder()
                            .name("cf_clearance")
                            .value("builtin")
                            .domain(request.url.host)
                            .path("/")
                            .build(),
                    ),
                )
                true
            }

        val helper = AndroidNetworkHelper(context, config, solver)

        target.enqueue(
            MockResponse
                .Builder()
                .code(403)
                .setHeader(name = "Server", value = "cloudflare")
                .body("""<div id="challenge-error-title">challenge</div>""")
                .build(),
        )
        target.enqueue(MockResponse.Builder().body("ok").build())

        helper.client.newCall(Request.Builder().url(target.url("/page")).build()).execute().use { response ->
            assertEquals(200, response.code)
        }

        assertEquals(listOf(target.url("/page").toString()), solverCalls)
        val first = target.takeRequest()
        val retried = target.takeRequest()

        assertTrue(first.headers["Cookie"].isNullOrEmpty())
        assertTrue(retried.headers["Cookie"].orEmpty().contains("cf_clearance=builtin"))
        helper.client.cache?.close()
    }

    private fun flareSolution(targetHost: String): String =
        """
        {"status":"ok","message":"solved","solution":{"userAgent":"Mozilla/5.0 Flare","cookies":[
          {"name":"cf_clearance","value":"fresh","domain":"$targetHost","path":"/"},
          {"name":"leak","value":"x","domain":"other.example","path":"/"}
        ]}}
        """.trimIndent()
}
