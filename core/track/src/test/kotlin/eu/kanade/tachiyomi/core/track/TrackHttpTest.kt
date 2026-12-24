package eu.kanade.tachiyomi.core.track

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.buffer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

private const val SYNC_ID = 1

@Suppress("MissingUseCall") // The bodies are in memory, and bodyText closes them.
class TrackHttpTest {
    private val readers = ConcurrentHashMap.newKeySet<Thread>()
    private val request = Request.Builder().url("https://tracker.example/").build()

    @Test
    fun `the body is never read on the caller's thread`() {
        val text = runBlocking { client(body = "found").awaitSuccess(SYNC_ID, request).bodyText(SYNC_ID) }

        assertEquals("found", text)
        assertFalse(Thread.currentThread() in readers)
    }

    @Test
    fun `a longer body is cut one byte past the limit, off the caller's thread`() {
        val bytes =
            runBlocking {
                client(body = "0123456789")
                    .awaitSuccess(syncId = SYNC_ID, request = request, maxBytes = 4)
                    .use { response -> response.body.string() }
            }

        assertEquals("01234", bytes)
        assertFalse(Thread.currentThread() in readers)
    }

    @Test
    fun `a body that breaks off fails the call`() {
        assertThrows(IOException::class.java) {
            runBlocking { client(body = "cut", isBroken = true).awaitSuccess(SYNC_ID, request) }
        }
    }

    // Answers without a server, noting which threads read the body.
    private fun client(
        body: String,
        isBroken: Boolean = false,
    ): OkHttpClient {
        val answer =
            Interceptor { chain ->
                Response
                    .Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(NotingSource(Buffer().writeUtf8(body), isBroken).buffer().asResponseBody())
                    .build()
            }

        return OkHttpClient.Builder().addInterceptor(answer).build()
    }

    private inner class NotingSource(
        body: Buffer,
        private val isBroken: Boolean,
    ) : ForwardingSource(body) {
        override fun read(
            sink: Buffer,
            byteCount: Long,
        ): Long {
            readers += Thread.currentThread()

            if (isBroken) throw IOException("connection closed")

            return super.read(sink, minOf(a = byteCount, b = 1))
        }
    }
}
