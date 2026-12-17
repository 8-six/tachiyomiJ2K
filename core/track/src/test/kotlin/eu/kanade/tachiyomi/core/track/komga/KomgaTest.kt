package eu.kanade.tachiyomi.core.track.komga

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.InterruptedIOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class KomgaTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    private val seriesUrl: String
        get() = server.url(SERIES_PATH).toString()

    private val readListUrl: String
        get() = server.url(READLIST_PATH).toString()

    @BeforeEach
    fun startServer() {
        server.start()
    }

    @AfterEach
    fun stopServer() {
        server.close()
    }

    @Test
    fun `a series matches with its v2 progress`() =
        runTest {
            server.enqueue(json("series.json"))
            server.enqueue(json("progress_v2.json"))

            val match = checkNotNull(service().match(seriesUrl))

            val series = server.takeRequest()
            val progress = server.takeRequest()

            assertEquals("GET", series.method)
            assertEquals(SERIES_PATH, series.url.encodedPath)
            assertEquals("max-age=600", series.headers["Cache-Control"])
            assertNull(series.headers["Authorization"])
            assertEquals("GET", progress.method)
            assertEquals("/api/v2/series/$SERIES_ID/read-progress/tachiyomi", progress.url.encodedPath)
            assertEquals("max-age=600", progress.headers["Cache-Control"])
            assertEquals(
                Track(
                    syncId = TrackerIds.KOMGA,
                    title = "Vinland Saga",
                    trackingUrl = seriesUrl,
                    totalChapters = SERIES_BOOKS,
                    status = Komga.READING,
                    lastChapterRead = SERIES_LAST_READ,
                ),
                match.track,
            )
            assertEquals("$seriesUrl/thumbnail", match.coverUrl)
            assertEquals(
                "Thorfinn, son of a legendary warrior, follows the mercenary who killed his father.",
                match.summary,
            )
            assertEquals("ONGOING", match.publishingStatus)
        }

    @Test
    fun `a read list matches with its v1 progress counted by book index`() =
        runTest {
            server.enqueue(json("readlist.json"))
            server.enqueue(json("readlist_progress.json"))

            val match = checkNotNull(service().match(readListUrl))

            assertEquals(READLIST_PATH, server.takeRequest().url.encodedPath)
            assertEquals("$READLIST_PATH/read-progress/tachiyomi", server.takeRequest().url.encodedPath)
            assertEquals(
                Track(
                    syncId = TrackerIds.KOMGA,
                    title = "Batman: Year One reading order",
                    trackingUrl = readListUrl,
                    totalChapters = READLIST_BOOKS,
                    status = Komga.READING,
                    lastChapterRead = READLIST_LAST_READ,
                ),
                match.track,
            )
            assertEquals("$readListUrl/thumbnail", match.coverUrl)
            assertEquals("", match.summary)
        }

    @Test
    fun `the status comes from the book counts as in J2K`() =
        runTest {
            val service = service()

            assertEquals(Komga.UNREAD, matchedStatus(service, "progress_v2_unread.json"))
            assertEquals(Komga.COMPLETED, matchedStatus(service, "progress_v2_completed.json"))
            // An empty series counts every book as unread first, as J2K's when does.
            assertEquals(Komga.UNREAD, matchedStatus(service, "progress_v2_empty.json"))
        }

    @Test
    fun `match finds nothing when the server refuses, answers garbage or the url is no url`() =
        runTest {
            val service = service()

            server.enqueue(json(name = "unauthorized.json", code = HTTP_NOT_FOUND))
            assertNull(service.match(seriesUrl))

            server.enqueue(MockResponse.Builder().body(fixture("malformed.txt")).build())
            assertNull(service.match(seriesUrl))

            server.enqueue(json("series_without_metadata.json"))
            assertNull(service.match(seriesUrl))

            assertNull(service.match("not a url"))
            assertEquals(EXPECTED_MATCH_CALLS, server.requestCount)
        }

    @Test
    fun `match finds nothing when the server never answers`() =
        runTest {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            assertNull(service().match(seriesUrl))
        }

    @Test
    fun `cancelling a match cancels the call instead of finding nothing`() =
        runTest {
            // No short timeout: only the cancellation can end this call.
            val client = longTimeoutClient()
            val service = service(client)

            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            val match = async(start = CoroutineStart.UNDISPATCHED) { service.match(seriesUrl) }

            server.takeRequest()
            val idle = CountDownLatch(1)

            client.dispatcher.idleCallback = Runnable { idle.countDown() }
            match.cancel()
            match.join()

            assertTrue(match.isCancelled)
            assertFails<CancellationException> { match.await() }
            assertTrue(idle.await(LONG_TIMEOUT_SECONDS, TimeUnit.SECONDS))
        }

    @Test
    fun `cancelling a refresh cancels the call`() =
        runTest {
            val client = longTimeoutClient()
            val service = service(client)

            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            val refresh = async(start = CoroutineStart.UNDISPATCHED) { service.refresh(local()) }

            server.takeRequest()
            val idle = CountDownLatch(1)

            client.dispatcher.idleCallback = Runnable { idle.countDown() }
            refresh.cancel()
            refresh.join()

            assertTrue(refresh.isCancelled)
            assertFails<CancellationException> { refresh.await() }
            assertTrue(idle.await(LONG_TIMEOUT_SECONDS, TimeUnit.SECONDS))
        }

    @Test
    fun `a refresh that never gets an answer times out`() {
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

        assertFails<InterruptedIOException> { service().refresh(local()) }
    }

    @Test
    fun `a 401 is unauthorized without credentials or the url in the message`() {
        TrackCredentials(store).saveCredentials(syncId = TrackerIds.KOMGA, username = "user", password = FAKE_TOKEN)

        server.enqueue(json(name = "unauthorized.json", code = HTTP_UNAUTHORIZED))

        val error = assertFails<TrackerException.Unauthorized> { service().refresh(local()) }

        assertEquals(TrackerIds.KOMGA, error.syncId)
        assertFalse(FAKE_TOKEN in error.message.orEmpty())
        assertFalse(FAKE_TOKEN in error.toString())
        assertFalse(SERIES_ID in error.message.orEmpty())
    }

    @Test
    fun `malformed json is an invalid response`() {
        server.enqueue(json("series.json"))
        server.enqueue(MockResponse.Builder().body(fixture("malformed.txt")).build())

        val error = assertFails<TrackerException.InvalidResponse> { service().refresh(local()) }

        assertFalse("booksReadCount" in error.message.orEmpty())
    }

    @Test
    fun `refresh takes the progress, status and chapter count from Komga and keeps the rest`() =
        runTest {
            server.enqueue(json("series.json"))
            server.enqueue(json("progress_v2_completed.json"))

            val local = local()
            val refreshed = service().refresh(local)

            assertEquals(
                local.copy(
                    status = Komga.COMPLETED,
                    lastChapterRead = SERIES_BOOKS.toFloat(),
                    totalChapters = SERIES_BOOKS,
                ),
                refreshed,
            )
        }

    @Test
    fun `add sends the series progress by sort number and returns Komga's entry`() =
        runTest {
            server.enqueue(MockResponse.Builder().code(HTTP_NO_CONTENT).build())
            server.enqueue(json("series.json"))
            server.enqueue(json("progress_v2.json"))

            val added = service().add(local().copy(status = Komga.UNREAD, lastChapterRead = SERIES_LAST_READ))

            val put = server.takeRequest()

            assertEquals("PUT", put.method)
            assertEquals("/api/v2/series/$SERIES_ID/read-progress/tachiyomi", put.url.encodedPath)
            assertEquals("application/json; charset=utf-8", put.headers["Content-Type"])
            assertEquals(parse("""{"lastBookNumberSortRead":5.5}"""), put.jsonBody())
            assertEquals(SERIES_PATH, server.takeRequest().url.encodedPath)
            assertEquals("/api/v2/series/$SERIES_ID/read-progress/tachiyomi", server.takeRequest().url.encodedPath)
            assertEquals(
                Track(
                    syncId = TrackerIds.KOMGA,
                    id = TRACK_ID,
                    workId = WORK_ID,
                    title = "Vinland Saga",
                    trackingUrl = seriesUrl,
                    totalChapters = SERIES_BOOKS,
                    status = Komga.READING,
                    lastChapterRead = SERIES_LAST_READ,
                ),
                added,
            )
        }

    @Test
    fun `update sends a read list's progress by book index`() =
        runTest {
            server.enqueue(MockResponse.Builder().code(HTTP_NO_CONTENT).build())
            server.enqueue(json("readlist.json"))
            server.enqueue(json("readlist_progress.json"))

            val track =
                Track(
                    syncId = TrackerIds.KOMGA,
                    id = TRACK_ID,
                    workId = WORK_ID,
                    title = "Batman: Year One reading order",
                    trackingUrl = readListUrl,
                    status = Komga.UNREAD,
                    lastChapterRead = READLIST_LAST_READ,
                    totalChapters = READLIST_BOOKS,
                )

            val updated = service().update(track = track, setToRead = true)

            val put = server.takeRequest()

            assertEquals("PUT", put.method)
            assertEquals("$READLIST_PATH/read-progress/tachiyomi", put.url.encodedPath)
            assertEquals(parse("""{"lastBookRead":2}"""), put.jsonBody())
            assertEquals(Komga.READING, updated.status)
            assertEquals(READLIST_LAST_READ, updated.lastChapterRead)
            assertEquals(TRACK_ID, updated.id)
            assertEquals(WORK_ID, updated.workId)
        }

    @Test
    fun `a refused update is unauthorized and reads nothing back`() {
        server.enqueue(json(name = "unauthorized.json", code = HTTP_UNAUTHORIZED))

        assertFails<TrackerException.Unauthorized> { service().update(local()) }

        assertEquals(1, server.requestCount)
    }

    @Test
    fun `bind keeps the track as it is, whether Komga has progress on it or not`() =
        runTest {
            val service = service()
            val listed = local().copy(status = Komga.READING, lastChapterRead = SERIES_LAST_READ)
            val fresh = Track(syncId = TrackerIds.KOMGA, workId = WORK_ID, trackingUrl = seriesUrl)

            assertEquals(listed, service.bind(listed))
            assertEquals(fresh, service.bind(fresh))
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `search finds nothing and asks nothing, for manga and novels alike`() =
        runTest {
            val service = service()

            assertTrue(service.search("Vinland Saga").isEmpty())
            assertTrue(service.search(query = "Vinland Saga", novel = true).isEmpty())
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `nothing is removed from Komga`() =
        runTest {
            assertFalse(service().removeFromService(local()))
            assertEquals(0, server.requestCount)
        }

    private suspend fun matchedStatus(
        service: Komga,
        progress: String,
    ): Int? {
        server.enqueue(json("series.json"))
        server.enqueue(json(progress))

        return service.match(seriesUrl)?.run { track.status }
    }

    private fun local(): Track =
        Track(
            syncId = TrackerIds.KOMGA,
            id = TRACK_ID,
            workId = WORK_ID,
            title = "Vinland Saga (local)",
            trackingUrl = seriesUrl,
            status = Komga.READING,
            lastChapterRead = 2f,
            totalChapters = 2,
        )

    private fun service(client: OkHttpClient = TrackTestClients.client()): Komga =
        Komga(credentials = TrackCredentials(store), client = client)

    private fun longTimeoutClient(): OkHttpClient =
        OkHttpClient
            .Builder()
            .readTimeout(LONG_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

    private fun fixture(name: String): String = checkNotNull(javaClass.getResource("/trackers/komga/$name")).readText()

    private fun json(
        name: String,
        code: Int = HTTP_OK,
    ): MockResponse =
        MockResponse
            .Builder()
            .code(code)
            .setHeader(name = "Content-Type", value = "application/json")
            .body(fixture(name))
            .build()

    private fun parse(text: String): JsonElement = Json.parseToJsonElement(text)

    private fun RecordedRequest.jsonBody(): JsonElement = parse(checkNotNull(body).utf8())

    private inline fun <reified T : Throwable> assertFails(noinline block: suspend () -> Unit): T =
        assertThrows<T> { runBlocking { block() } }

    private companion object {
        const val SERIES_ID = "0C6N0DXTZQ1KD"
        const val SERIES_PATH = "/api/v1/series/$SERIES_ID"
        const val READLIST_PATH = "/api/v1/readlists/0C9RVQ2A1H8XG"
        const val SERIES_BOOKS = 14
        const val SERIES_LAST_READ = 5.5f
        const val READLIST_BOOKS = 5
        const val READLIST_LAST_READ = 2f
        const val TRACK_ID = 7L
        const val WORK_ID = 42L
        const val FAKE_TOKEN = "fake-token"
        const val EXPECTED_MATCH_CALLS = 3
        const val HTTP_OK = 200
        const val HTTP_NO_CONTENT = 204
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_NOT_FOUND = 404
        const val LONG_TIMEOUT_SECONDS = 30L
    }
}
