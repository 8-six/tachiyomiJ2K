@file:Suppress("MissingUseCall") // MockWebServer owns the dispatcher and the response buffers.

package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.ioFailure
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit

class AnilistNetworkTest {
    private val server = MockWebServer()
    private val store = FakeTrackStore()

    @BeforeEach
    fun setUp() {
        server.start()
        AnilistTestSupport.logIn(store)
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `a server that never answers times out`() =
        runTest {
            server.enqueue(MockResponse.Builder().headersDelay(STALL_SECONDS, TimeUnit.SECONDS).build())
            val anilist = AnilistTestSupport.service(server, store)

            val error = ioFailure { anilist.search("one piece") }

            assertInstanceOf(InterruptedIOException::class.java, error)
        }

    @Test
    fun `cancelling the caller cancels the request`() =
        runTest {
            server.enqueue(MockResponse.Builder().headersDelay(STALL_SECONDS, TimeUnit.SECONDS).build())
            val anilist = AnilistTestSupport.service(server, store)
            var cause: Throwable? = null

            val job = launch { anilist.search("one piece") }

            job.invokeOnCompletion { cause = it }
            testScheduler.runCurrent()
            server.takeRequest()
            job.cancel()
            job.join()

            assertTrue(job.isCancelled)
            assertInstanceOf(CancellationException::class.java, cause)
        }

    @Test
    fun `the rate limit holds a request until a permit frees up`() {
        server.enqueue(json("delete.json"))
        server.enqueue(json("delete.json"))
        val client =
            OkHttpClient
                .Builder()
                .addInterceptor(AnilistRateLimit(permits = 1, periodMillis = PERIOD_MILLIS))
                .build()
        val request = Request.Builder().url(server.url("/")).build()
        val start = System.nanoTime()

        client.newCall(request).execute().close()
        client.newCall(request).execute().close()

        val elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)

        assertTrue(elapsed >= PERIOD_MILLIS, "elapsed $elapsed ms")
    }

    private companion object {
        const val STALL_SECONDS = 5L
        const val PERIOD_MILLIS = 300L
    }
}
