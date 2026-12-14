package eu.kanade.tachiyomi.network.interceptor

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.concurrent.TimeUnit

class RateLimiterTest {
    private val server = MockWebServer()

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `requests over the permit count wait for the oldest permit to age out`() {
        var now = 0L
        val sleeps = mutableListOf<Long>()
        val limiter =
            RateLimiter(
                permits = 2,
                period = 1_000,
                unit = TimeUnit.MILLISECONDS,
                timeSource = { now },
                sleeper = { millis ->
                    sleeps += millis
                    now += millis
                },
            )

        limiter.acquire { false }
        now = 100
        limiter.acquire { false }
        now = 200
        limiter.acquire { false }
        limiter.acquire { false }

        assertEquals(listOf(800L, 100L), sleeps)
        assertEquals(1_100L, now)
    }

    @Test
    fun `an old window passes without sleeping`() {
        var now = 0L
        val sleeps = mutableListOf<Long>()
        val limiter =
            RateLimiter(
                permits = 1,
                period = 1_000,
                unit = TimeUnit.MILLISECONDS,
                timeSource = { now },
                sleeper = { millis ->
                    sleeps += millis
                    now += millis
                },
            )

        limiter.acquire { false }
        now = 1_500
        limiter.acquire { false }

        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun `a canceled call is rejected before it takes a permit`() {
        val limiter = RateLimiter(permits = 1, period = 1_000, unit = TimeUnit.MILLISECONDS)

        assertThrows(IOException::class.java) {
            limiter.acquire { true }
        }
    }

    @Test
    fun `the specific host interceptor only limits its host`() {
        server.start()
        server.enqueue(MockResponse.Builder().body("a").build())
        server.enqueue(MockResponse.Builder().body("b").build())
        server.enqueue(MockResponse.Builder().body("c").build())
        var now = 0L
        val sleeps = mutableListOf<Long>()
        val matchingLimiter =
            RateLimiter(
                permits = 1,
                period = 1_000,
                unit = TimeUnit.MILLISECONDS,
                timeSource = { now },
                sleeper = { millis ->
                    sleeps += millis
                    now += millis
                },
            )
        val unrelatedLimiter =
            RateLimiter(
                permits = 1,
                period = 1_000,
                unit = TimeUnit.MILLISECONDS,
                timeSource = { now },
                sleeper = { millis -> sleeps += millis },
            )
        val host = server.url("/").host
        val otherHost = if (host == "localhost") "127.0.0.1" else "localhost"
        val otherUrl =
            server
                .url("/")
                .newBuilder()
                .host(otherHost)
                .build()
        val client =
            OkHttpClient
                .Builder()
                .addInterceptor(SpecificHostRateLimitInterceptor(host, matchingLimiter))
                .addInterceptor(SpecificHostRateLimitInterceptor("other.example.com", unrelatedLimiter))
                .build()

        repeat(2) {
            client.newCall(Request.Builder().url(server.url("/")).build()).execute().use { response ->
                assertEquals(200, response.code)
            }
        }

        client.newCall(Request.Builder().url(otherUrl).build()).execute().use { response ->
            assertEquals(200, response.code)
        }

        assertEquals(listOf(1_000L), sleeps)
    }
}
