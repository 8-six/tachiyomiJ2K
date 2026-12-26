package eu.kanade.tachiyomi.network.interceptor

import eu.kanade.tachiyomi.network.AndroidCookieJar
import eu.kanade.tachiyomi.network.ChallengeSolver
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Cookie
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class CloudflareInterceptorTest {
    private val server = MockWebServer()
    private val jar = AndroidCookieJar()

    @Before
    fun setUp() {
        jar.removeAll()
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun challengeResponse(): MockResponse =
        MockResponse
            .Builder()
            .code(403)
            .setHeader(name = "Server", value = "cloudflare")
            .body("<html><title>Just a moment...</title>challenge</html>")
            .build()

    @Test
    fun `a solved challenge retries the request with the clearance cookie`() {
        server.enqueue(challengeResponse())
        server.enqueue(MockResponse.Builder().body("ok").build())
        val solverCalls = mutableListOf<String>()
        val solver =
            ChallengeSolver { request, oldClearance ->
                solverCalls += request.url.toString()
                assertTrue(oldClearance == null || oldClearance.name == "cf_clearance")
                jar.saveFromResponse(
                    request.url,
                    listOf(
                        Cookie
                            .Builder()
                            .name("cf_clearance")
                            .value("fresh")
                            .domain(request.url.host)
                            .path("/")
                            .build(),
                    ),
                )
                true
            }

        val client =
            OkHttpClient
                .Builder()
                .cookieJar(jar)
                .addInterceptor(CloudflareInterceptor(jar, solver))
                .build()

        client.newCall(Request.Builder().url(server.url("/page")).build()).execute().use { response ->
            assertEquals(200, response.code)
            assertEquals("ok", response.body.string())
        }

        assertEquals(listOf(server.url("/page").toString()), solverCalls)
        val first = server.takeRequest()
        val retried = server.takeRequest()

        assertTrue(first.headers["Cookie"].isNullOrEmpty())
        assertNotNull(retried.headers["Cookie"])
        assertTrue(retried.headers["Cookie"].orEmpty().contains("cf_clearance=fresh"))
    }

    @Test
    fun `a failed challenge solve throws an io error`() {
        server.enqueue(challengeResponse())
        val solver = ChallengeSolver { _, _ -> false }
        val client =
            OkHttpClient
                .Builder()
                .cookieJar(jar)
                .addInterceptor(CloudflareInterceptor(jar, solver))
                .build()

        val error =
            assertThrows(IOException::class.java) {
                client.newCall(Request.Builder().url(server.url("/page")).build()).execute().use { }
            }

        assertEquals("Failed to bypass the Cloudflare challenge", error.message)
    }

    @Test
    fun `a response without the cloudflare server header is not a challenge`() {
        server.enqueue(
            MockResponse
                .Builder()
                .code(403)
                .setHeader(name = "Server", value = "nginx")
                .body("forbidden")
                .build(),
        )
        val solverCalls = mutableListOf<Request>()
        val solver =
            ChallengeSolver { request, _ ->
                solverCalls += request
                true
            }

        val client =
            OkHttpClient
                .Builder()
                .cookieJar(jar)
                .addInterceptor(CloudflareInterceptor(jar, solver))
                .build()

        client.newCall(Request.Builder().url(server.url("/page")).build()).execute().use { response ->
            assertEquals(403, response.code)
            assertEquals("forbidden", response.body.string())
        }

        assertTrue(solverCalls.isEmpty())
    }

    @Test
    fun `a 403 origin block page behind cloudflare is returned without the solver`() {
        server.enqueue(
            MockResponse
                .Builder()
                .code(403)
                .setHeader(name = "Server", value = "cloudflare")
                .body("<html><head><title>Bot Verification</title></head><body>Bot Verification</body></html>")
                .build(),
        )
        val solverCalls = mutableListOf<Request>()
        val solver =
            ChallengeSolver { request, _ ->
                solverCalls += request
                true
            }

        val client =
            OkHttpClient
                .Builder()
                .cookieJar(jar)
                .addInterceptor(CloudflareInterceptor(jar, solver))
                .build()

        client.newCall(Request.Builder().url(server.url("/page")).build()).execute().use { response ->
            assertEquals(403, response.code)
            assertTrue(response.body.string().contains("Bot Verification"))
        }

        assertTrue(solverCalls.isEmpty())
    }

    @Test
    fun `the cf-mitigated challenge header still sends the page to the solver`() {
        server.enqueue(
            MockResponse
                .Builder()
                .code(403)
                .setHeader(name = "cf-mitigated", value = "challenge")
                .body("<html>managed challenge</html>")
                .build(),
        )
        server.enqueue(MockResponse.Builder().body("ok").build())
        val solverCalls = mutableListOf<Request>()
        val solver =
            ChallengeSolver { request, _ ->
                solverCalls += request
                true
            }

        val client =
            OkHttpClient
                .Builder()
                .cookieJar(jar)
                .addInterceptor(CloudflareInterceptor(jar, solver))
                .build()

        client.newCall(Request.Builder().url(server.url("/page")).build()).execute().use { response ->
            assertEquals(200, response.code)
            assertEquals("ok", response.body.string())
        }

        assertEquals(1, solverCalls.size)
    }
}
