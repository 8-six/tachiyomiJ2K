package eu.kanade.tachiyomi.data.network

import android.graphics.Bitmap
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.ui.cover.CoverImageLoader
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Headers
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SourceCoverRequestsTest {
    // A server can get the port of the test before it, whose covers are still on disk.
    private val folder = UUID.randomUUID()
    private val context = RuntimeEnvironment.getApplication()
    private val server = MockWebServer()
    private val registry = SourceRegistry()

    // An in-memory buffer holds nothing to close.
    @Suppress("MissingUseCall")
    @Before
    fun start() {
        server.start()
        val picture = pngBytes()

        repeat(RESPONSES) {
            val body = Buffer()

            body.write(picture)
            server.enqueue(MockResponse.Builder().body(body).build())
        }

        registry.replace("first", listOf(HeaderSource(id = 1L, referer = "https://first.example/")))
        registry.replace("second", listOf(HeaderSource(id = 2L, referer = "https://second.example/")))
    }

    @After
    fun stop() {
        server.close()
    }

    @Test
    fun `a cover is asked for with its own source's headers and client`() =
        runBlocking {
            load(sourceId = 2L, path = "/cover.png")

            val request = takeRequest()

            assertEquals("https://second.example/", request.headers["Referer"])
            assertEquals("client-2", request.headers["X-Client"])
        }

    @Test
    fun `the cover of a merged work is asked for as its member's source asks`() =
        runBlocking {
            load(sourceId = MERGED_SOURCE_ID, path = "/cover.png")

            assertEquals("https://second.example/", takeRequest().headers["Referer"])
        }

    @Test
    fun `a merged cover that no member has does not wait for the extensions`() =
        runBlocking {
            var waits = 0

            load(sourceId = MERGED_SOURCE_ID, path = "/other.png") { waits++ }

            assertEquals(0, waits)
        }

    @Test
    fun `a cover of a source that is not installed carries no source's headers`() =
        runBlocking {
            load(sourceId = 9L, path = "/cover.png")

            val request = takeRequest()

            assertNull(request.headers["Referer"])
            assertNull(request.headers["X-Client"])
        }

    @Test
    fun `a source that loads after the cover was asked for is still used`() =
        runBlocking {
            load(sourceId = 3L, path = "/late.png") {
                registry.replace("third", listOf(HeaderSource(id = 3L, referer = "https://third.example/")))
            }

            assertEquals("https://third.example/", takeRequest().headers["Referer"])
        }

    @Test
    fun `a picture fetched once is found on disk under its url`() =
        runBlocking {
            load(sourceId = 1L, path = "/shared.png")
            load(sourceId = 1L, path = "/shared.png")

            assertEquals(1, server.requestCount)
        }

    private fun takeRequest(): RecordedRequest =
        checkNotNull(server.takeRequest(REQUEST_SECONDS, TimeUnit.SECONDS)) { "the server was asked for nothing" }

    private suspend fun load(
        sourceId: Long,
        path: String,
        firstLoad: () -> Unit = {},
    ) {
        val loader =
            CoverImageLoader.create(
                context = context,
                customCovers = { null },
                sourceCovers =
                    AppSourceCoverRequests(
                        registry = registry,
                        memberSourceOf = { url -> 2L.takeIf { url.endsWith("/cover.png") } },
                        awaitSources = { firstLoad() },
                    ),
            )
        val request =
            ImageRequest
                .Builder(context)
                .data(sourceCover(sourceId = sourceId, url = server.url("/$folder$path").toString()))
                .memoryCachePolicy(CachePolicy.DISABLED)
                .build()

        val result = loader.execute(request)

        assertEquals(SuccessResult::class, result::class)
    }

    private fun pngBytes(): ByteArray {
        val bitmap = Bitmap.createBitmap(COVER_SIZE, COVER_SIZE, Bitmap.Config.ARGB_8888)
        val output = ByteArrayOutputStream()

        bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)

        return output.toByteArray()
    }

    private class HeaderSource(
        override val id: Long,
        private val referer: String,
    ) : HttpSource() {
        override val name: String = "Fake $id"

        @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
        override val lang: String = "en"

        override val language: String = "en"
        override val supportsLatest: Boolean = true
        override val baseUrl: String = referer

        override val client: OkHttpClient = markedClient()

        private fun markedClient(): OkHttpClient {
            val builder = OkHttpClient.Builder()

            builder.addInterceptor { chain ->
                val marked = chain.request().newBuilder()

                marked.header(name = "X-Client", value = "client-$id")

                // Handed on to OkHttp, which closes it with the call.
                @Suppress("MissingUseCall")
                chain.proceed(marked.build())
            }

            return builder.build()
        }

        override fun headersBuilder(): Headers.Builder = Headers.Builder().add(name = "Referer", value = referer)
    }

    private companion object {
        const val REQUEST_SECONDS = 10L
        const val RESPONSES = 2
        const val COVER_SIZE = 24
        const val PNG_QUALITY = 100
    }
}
