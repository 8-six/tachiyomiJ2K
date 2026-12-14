@file:Suppress("MultilineRawStringIndentation") // JSON fixtures keep their shape.

package eu.kanade.tachiyomi.network.interceptor

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Cookie
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

class FlareSolverrInterceptorTest {
    private val server = MockWebServer()
    private val client = OkHttpClient()

    private val okBody =
        """
        {"status":"ok","message":"Challenge solved!","solution":{"url":"https://example.org/","status":200,
        "userAgent":"Mozilla/5.0 Test",
        "cookies":[
          {"name":"cf_clearance","value":"abc","domain":".example.org","path":"/","expiry":2000000000,"httpOnly":true,"secure":true},
          {"name":"other","value":"1","domain":"example.org","path":"/","expires":-1}
        ]}}
        """.trimIndent()

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `sends a request get with the cookies and parses the solution`() {
        server.enqueue(MockResponse.Builder().body(okBody).build())
        val cookie =
            Cookie
                .Builder()
                .name("session")
                .value("s1")
                .domain("example.org")
                .build()

        val solution =
            requireNotNull(
                FlareSolverrInterceptor.solve(
                    client = client,
                    serverUrl = server.url("/").toString(),
                    targetUrl = "https://example.org/",
                    timeoutSeconds = 60,
                    cookies = listOf(cookie),
                ),
            )

        assertEquals("Mozilla/5.0 Test", solution.userAgent)
        val clearance = solution.cookies.first { it.name == "cf_clearance" }

        assertEquals("abc", clearance.value)
        assertEquals("example.org", clearance.domain)
        assertTrue(clearance.secure)
        assertTrue(clearance.httpOnly)
        assertEquals(2_000_000_000_000L, clearance.expiresAt)

        val request = server.takeRequest()

        assertEquals("POST", request.method)
        assertEquals("/v1", request.url.encodedPath)
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject

        assertEquals("request.get", body.getValue("cmd").jsonPrimitive.content)
        assertEquals("https://example.org/", body.getValue("url").jsonPrimitive.content)
        assertEquals("60000", body.getValue("maxTimeout").jsonPrimitive.content)
        val sentCookie =
            body
                .getValue("cookies")
                .jsonArray
                .first()
                .jsonObject

        assertEquals("session", sentCookie.getValue("name").jsonPrimitive.content)
        assertEquals("s1", sentCookie.getValue("value").jsonPrimitive.content)
    }

    @Test
    fun `a url that already ends in v1 is kept`() {
        server.enqueue(MockResponse.Builder().body(okBody).build())

        FlareSolverrInterceptor.solve(
            client = client,
            serverUrl = server.url("/v1/").toString(),
            targetUrl = "https://example.org/",
            timeoutSeconds = 30,
        )

        assertEquals("/v1", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `an error status is reported with the message`() {
        server.enqueue(
            MockResponse
                .Builder()
                .code(500)
                .body("""{"status":"error","message":"Timeout"}""")
                .build(),
        )

        val error =
            assertThrows(IOException::class.java) {
                FlareSolverrInterceptor.solve(
                    client = client,
                    serverUrl = server.url("/").toString(),
                    targetUrl = "https://example.org/",
                    timeoutSeconds = 30,
                )
            }

        assertEquals("Timeout", error.message)
    }

    @Test
    fun `garbage from the server is an io error`() {
        server.enqueue(MockResponse.Builder().body("<html>nope</html>").build())

        assertThrows(IOException::class.java) {
            FlareSolverrInterceptor.solve(
                client = client,
                serverUrl = server.url("/").toString(),
                targetUrl = "https://example.org/",
                timeoutSeconds = 30,
            )
        }
    }

    @Test
    fun `invalid url is rejected`() {
        assertThrows(IOException::class.java) {
            FlareSolverrInterceptor.solve(
                client = client,
                serverUrl = "not a url",
                targetUrl = "https://example.org/",
                timeoutSeconds = 30,
            )
        }
    }

    @Test
    fun `a response over the size limit is rejected`() {
        server.enqueue(MockResponse.Builder().body("x".repeat(1_048_577)).build())

        val error =
            assertThrows(IOException::class.java) {
                FlareSolverrInterceptor.solve(
                    client = client,
                    serverUrl = server.url("/").toString(),
                    targetUrl = "https://example.org/",
                    timeoutSeconds = 30,
                )
            }

        assertTrue(error.message.orEmpty().contains("larger"))
    }

    @Test
    fun `malformed cookies are dropped and valid ones survive`() {
        val body =
            """
            {"status":"ok","solution":{"userAgent":"Mozilla/5.0 Test","cookies":[
              {"name":"","value":"bad","domain":"example.org"},
              "not-an-object",
              {"name":123,"value":"bad"},
              {"name":"good","value":"1","domain":"example.org","path":"/"}
            ]}}
            """.trimIndent()

        server.enqueue(MockResponse.Builder().body(body).build())

        val solution =
            requireNotNull(
                FlareSolverrInterceptor.solve(
                    client = client,
                    serverUrl = server.url("/").toString(),
                    targetUrl = "https://example.org/",
                    timeoutSeconds = 30,
                ),
            )

        assertEquals(listOf("good"), solution.cookies.map { it.name })
    }

    @Test
    fun `a solution without a user agent is null`() {
        server.enqueue(
            MockResponse
                .Builder()
                .body("""{"status":"ok","solution":{"cookies":[]}}""")
                .build(),
        )

        val solution =
            FlareSolverrInterceptor.solve(
                client = client,
                serverUrl = server.url("/").toString(),
                targetUrl = "https://example.org/",
                timeoutSeconds = 30,
            )

        assertEquals(null, solution)
    }

    @Test
    fun `test returns the solved user agent`() {
        server.enqueue(MockResponse.Builder().body(okBody).build())

        val userAgent = FlareSolverrInterceptor.test(server.url("/").toString(), 30)

        assertEquals("Mozilla/5.0 Test", userAgent)
        val sent = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject

        assertEquals("https://www.google.com/", sent.getValue("url").jsonPrimitive.content)
    }
}
