package eu.kanade.tachiyomi.network.interceptor

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class UserAgentInterceptorTest {
    private val server = MockWebServer()
    private val client =
        OkHttpClient
            .Builder()
            .addInterceptor(UserAgentInterceptor { "Tachi/1.0" })
            .build()

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `requests without a user agent get the default one`() {
        server.enqueue(MockResponse.Builder().body("ok").build())

        client.newCall(Request.Builder().url(server.url("/")).build()).execute().use { response ->
            assertEquals(200, response.code)
        }

        assertEquals("Tachi/1.0", server.takeRequest().headers["User-Agent"])
    }

    @Test
    fun `an explicit user agent is kept`() {
        server.enqueue(MockResponse.Builder().body("ok").build())

        val request =
            Request
                .Builder()
                .url(server.url("/"))
                .header(name = "User-Agent", value = "Custom/2.0")
                .build()

        client.newCall(request).execute().use { response ->
            assertEquals(200, response.code)
        }

        assertEquals("Custom/2.0", server.takeRequest().headers["User-Agent"])
    }
}
