package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.HID
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.USER_AGENT
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.json
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.mediaId
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.service
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.status
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

class ComicKTest {
    private val server = MockWebServer()

    private val academy =
        Track(syncId = TrackerIds.COMICK, workId = 10L, mediaId = mediaId, title = "Academy eseo Saranamgi")

    private val libraryPath = "/integrations/v1/me/library/$HID"

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `search finds manga titles with the app's headers and token`() =
        runTest {
            server.enqueue(json("search.json"))

            val results = service(server).search("The Extra's Academy")

            assertEquals(2, results.size)
            val first = results.first()

            assertEquals(
                Track(
                    syncId = TrackerIds.COMICK,
                    mediaId = mediaId,
                    title = "The Extra's Academy Survival Guide",
                    score = 8.61f,
                    trackingUrl = "https://comick.dev/comic/the-extra-s-academy-survival-guide",
                ),
                first.track,
            )
            assertEquals("https://meo.comick.pictures/xV9pQ1.jpg", first.coverUrl)
            assertTrue(first.summary.startsWith("Ed Rothstaylor"))
            assertEquals("Ongoing", first.publishingStatus)
            assertEquals("Manhwa", first.publishingType)
            assertEquals("2022", first.startDate)
            val second = results[1]

            assertEquals("kLm_k2Ri".asHidToLong(), second.track.mediaId)
            assertEquals(-1f, second.track.score)
            assertEquals("", second.coverUrl)
            assertEquals("", second.summary)
            // An unknown publishing status shows as nothing.
            assertEquals("", second.publishingStatus)
            assertEquals("Manga", second.publishingType)
            assertEquals("", second.startDate)
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/integrations/v1/titles", request.url.encodedPath)
            assertEquals("The Extra's Academy", request.url.queryParameter("q"))
            assertEquals("manga", request.url.queryParameter("media_type"))
            assertEquals("20", request.url.queryParameter("limit"))
            assertEquals("Bearer $FAKE_TOKEN", request.headers["Authorization"])
            assertEquals(USER_AGENT, request.headers["User-Agent"])
            assertEquals("application/json", request.headers["Accept"])
        }

    @Test
    fun `search cuts the query to the 100 characters ComicK takes`() =
        runTest {
            server.enqueue(json("search.json"))
            val query = "Academy ".repeat(n = 20)

            service(server).search(query = query, novel = true)

            val request = server.takeRequest()

            assertEquals(query.take(100), request.url.queryParameter("q"))
            // ComicK has no novels: a novel search looks for manga too.
            assertEquals("manga", request.url.queryParameter("media_type"))
        }

    @Test
    fun `search works logged out without a token`() =
        runTest {
            server.enqueue(json("search.json"))

            service(server = server, store = FakeTrackStore()).search("Academy")

            assertNull(server.takeRequest().headers["Authorization"])
        }

    @Test
    fun `an id search looks the title up by its hid`() =
        runTest {
            server.enqueue(json("title.json"))

            val results = service(server).search("id: 2mh3cADX")

            val result = results.single()

            assertEquals("2mh3cADX".asHidToLong(), result.track.mediaId)
            assertEquals("Hiatus", result.publishingStatus)
            assertEquals("Manhua", result.publishingType)
            assertEquals("2019", result.startDate)
            assertEquals("/integrations/v1/titles/2mh3cADX", server.takeRequest().url.encodedPath)
        }

    @Test
    fun `an id search for a title ComicK lacks finds nothing`() =
        runTest {
            server.enqueue(status(404))

            assertTrue(service(server).search("id:AAAAAAAA").isEmpty())
        }

    @Test
    fun `bind takes the entry already in the library and sends it back`() =
        runTest {
            server.enqueue(json("library_entry.json"))
            server.enqueue(json("library_entry.json"))

            val bound = service(server).bind(academy.copy(lastChapterRead = 3f, score = 2f))

            val lookup = server.takeRequest()

            assertEquals("GET", lookup.method)
            assertEquals(libraryPath, lookup.url.encodedPath)
            val update = server.takeRequest()

            assertEquals("PATCH", update.method)
            assertEquals(libraryPath, update.url.encodedPath)
            assertEquals("""{"rating":7,"status":3,"progress":{"number":"41.5"}}""", update.body?.utf8())
            assertEquals(ComicK.ON_HOLD, bound.status)
            assertEquals(41.5f, bound.lastChapterRead)
            assertEquals(7f, bound.score)
            // The title is ComicK's, the local ids stay.
            assertEquals("The Extra's Academy Survival Guide", bound.title)
            assertEquals(10L, bound.workId)
        }

    @Test
    fun `bind adds a title the library lacks as reading with no rating`() =
        runTest {
            server.enqueue(status(404))
            server.enqueue(status(204))

            val bound = service(server).bind(academy.copy(lastChapterRead = 12f, score = 6f))

            server.takeRequest()
            val add = server.takeRequest()

            assertEquals("PUT", add.method)
            assertEquals(libraryPath, add.url.encodedPath)
            assertTrue(checkNotNull(add.headers["Content-Type"]).startsWith("application/json"))
            assertEquals("""{"status":1,"rating":null,"progress":{"number":"12.0"}}""", add.body?.utf8())
            assertEquals(ComicK.READING, bound.status)
            assertEquals(0f, bound.score)
            assertEquals(12f, bound.lastChapterRead)
        }

    @Test
    fun `add keeps the status the new track info set and clears an empty progress`() =
        runTest {
            server.enqueue(status(200))
            val service = service(server)
            val info = NewTrackInfo(isAllRead = false, lastChapterRead = 0f, firstReadAt = 0L, lastReadAt = 0L)

            val added = service.add(service.withNewTrackInfo(track = academy, info = info))

            assertEquals("""{"status":5,"rating":null,"progress":null}""", server.takeRequest().body?.utf8())
            assertEquals(ComicK.PLAN_TO_READ, added.status)
        }

    @Test
    fun `update sends status, rating and progress and takes them back as ComicK saved them`() =
        runTest {
            server.enqueue(json("library_entry_updated.json"))
            val track =
                academy.copy(
                    status = ComicK.READING,
                    score = 9.4f,
                    lastChapterRead = 120f,
                    totalChapters = 120,
                    startedReadingDate = 1_700_000_000_000L,
                    finishedReadingDate = 1_710_000_000_000L,
                )

            val updated = service(server).update(track)

            val request = server.takeRequest()

            assertEquals("PATCH", request.method)
            assertEquals(libraryPath, request.url.encodedPath)
            // Finished, so completed; ComicK has no reading dates, so none are sent.
            assertEquals("""{"rating":9,"status":2,"progress":{"number":"120.0"}}""", request.body?.utf8())
            assertEquals(ComicK.COMPLETED, updated.status)
            assertEquals(120f, updated.lastChapterRead)
            assertEquals(9f, updated.score)
            assertEquals(1_700_000_000_000L, updated.startedReadingDate)
            assertEquals(1_710_000_000_000L, updated.finishedReadingDate)
            assertEquals("Academy eseo Saranamgi", updated.title)
        }

    @Test
    fun `update clears a missing rating and moves a planned entry with progress to reading when asked`() =
        runTest {
            server.enqueue(status(204))

            val updated =
                service(server).update(
                    track = academy.copy(status = ComicK.PLAN_TO_READ, lastChapterRead = 12f),
                    setToRead = true,
                )

            assertEquals(
                """{"rating":null,"status":1,"progress":{"number":"12.0"}}""",
                server.takeRequest().body?.utf8(),
            )
            // An empty answer leaves the track as it was sent.
            assertEquals(ComicK.READING, updated.status)
            assertEquals(12f, updated.lastChapterRead)
        }

    @Test
    fun `refresh takes the user's entry from ComicK`() =
        runTest {
            server.enqueue(json("library_entry.json"))

            val refreshed = service(server).refresh(academy.copy(lastChapterRead = 1f))

            assertEquals(ComicK.ON_HOLD, refreshed.status)
            assertEquals(41.5f, refreshed.lastChapterRead)
            assertEquals(7f, refreshed.score)
            assertEquals("The Extra's Academy Survival Guide", refreshed.title)
            assertEquals(10L, refreshed.workId)
            assertEquals(1, server.requestCount)
        }

    @Test
    fun `refresh reads a status ComicK added later as reading`() =
        runTest {
            server.enqueue(json("library_entry_unknown_status.json"))

            assertEquals(ComicK.READING, service(server).refresh(academy).status)
        }

    @Test
    fun `refresh of an entry gone from the library is NotFound`() {
        server.enqueue(status(404))

        val error = assertThrows<TrackerException.NotFound> { runTest { service(server).refresh(academy) } }

        assertEquals(TrackerIds.COMICK, error.syncId)
    }

    @Test
    fun `remove deletes the library entry`() =
        runTest {
            server.enqueue(status(204))

            assertTrue(service(server).removeFromService(academy))
            val request = server.takeRequest()

            assertEquals("DELETE", request.method)
            assertEquals(libraryPath, request.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", request.headers["Authorization"])
        }

    @Test
    fun `remove reports false when ComicK refuses or the id isn't a hid`() =
        runTest {
            server.enqueue(status(500))

            assertFalse(service(server).removeFromService(academy))
            assertFalse(service(server).removeFromService(academy.copy(mediaId = -1L)))
            assertEquals(1, server.requestCount)
        }

    @Test
    fun `a 401 is Unauthorized`() {
        server.enqueue(status(401))

        val error = assertThrows<TrackerException.Unauthorized> { runTest { service(server).refresh(academy) } }

        assertEquals(TrackerIds.COMICK, error.syncId)
    }

    @Test
    fun `another error is Http with its code`() {
        server.enqueue(status(429))

        val error = assertThrows<TrackerException.Http> { runTest { service(server).search("Academy") } }

        assertEquals(429, error.code)
    }

    @Test
    fun `a server that never answers times out`() {
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

        assertThrows<InterruptedIOException> { runTest { service(server).search("Academy") } }
    }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val search = async(start = CoroutineStart.UNDISPATCHED) { service(server).search("Academy") }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            search.cancel()
            search.join()

            assertTrue(search.isCancelled)
            assertThrows<CancellationException> { runBlocking { search.await() } }
        }

    @Test
    fun `malformed JSON is InvalidResponse`() {
        server.enqueue(MockResponse.Builder().body("""{"data": [{"hid": """).build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).search("Academy") } }
    }

    @Test
    fun `a library entry without its status is InvalidResponse`() {
        server.enqueue(MockResponse.Builder().body("""{"data": {"hid": "cjee7NwJ", "title": "T"}}""").build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).refresh(academy) } }
    }
}
