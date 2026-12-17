package eu.kanade.tachiyomi.core.track.suwayomi

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.BASIC_AUTH
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.FAKE_PASSWORD
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.FakeSourceSettings
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.LOGIN
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.TACHIDESK_SOURCE_ID
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.baseUrl
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.json
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.service
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.settings
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.status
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

class SuwayomiTest {
    private val server = MockWebServer()

    private val trackingUrl: String
        get() = "${baseUrl(server)}/api/v1/manga/42"

    private val tracked: Track
        get() =
            Track(
                syncId = TrackerIds.SUWAYOMI,
                id = 7L,
                workId = 10L,
                title = "One-Punch Man",
                lastChapterRead = 4f,
                status = Suwayomi.READING,
                trackingUrl = trackingUrl,
            )

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `match reads the manga id of the Tachidesk work on the configured server`() =
        runTest {
            server.enqueue(json("manga_reading.json"))
            val settings = settings(server)

            val match = checkNotNull(service(settings).match("42"))

            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/api/v1/manga/42/full", request.url.encodedPath)
            assertEquals(BASIC_AUTH, request.headers["Authorization"])
            assertEquals(setOf(TACHIDESK_SOURCE_ID), settings.askedSourceIds)
            assertEquals(
                Track(
                    syncId = TrackerIds.SUWAYOMI,
                    title = "One-Punch Man",
                    lastChapterRead = 3f,
                    totalChapters = 6,
                    status = Suwayomi.READING,
                    trackingUrl = trackingUrl,
                ),
                match.track,
            )
            assertEquals("$trackingUrl/thumbnail", match.coverUrl)
            assertEquals("Saitama is a hero who only became a hero for fun.", match.summary)
            assertEquals("ONGOING", match.publishingStatus)
        }

    @Test
    fun `match takes a full API URL as is`() =
        runTest {
            server.enqueue(json("manga_reading.json"))
            val otherUrl = server.url("/other/api/v1/manga/42").toString()

            val match = checkNotNull(service(server).match(otherUrl))

            assertEquals("/other/api/v1/manga/42/full", server.takeRequest().url.encodedPath)
            assertEquals(otherUrl, match.track.trackingUrl)
            assertEquals("$otherUrl/thumbnail", match.coverUrl)
        }

    @Test
    fun `the status comes from the unread count`() =
        runTest {
            server.enqueue(json("manga_unread.json"))
            server.enqueue(json("manga_completed.json"))
            val service = service(server)

            val unread = checkNotNull(service.match("42"))
            val completed = checkNotNull(service.match("42"))

            assertEquals(Suwayomi.UNREAD, unread.track.status)
            assertEquals(0f, unread.track.lastChapterRead)
            assertEquals("", unread.summary)
            assertEquals(Suwayomi.COMPLETED, completed.track.status)
            assertEquals(5f, completed.track.lastChapterRead)
        }

    @Test
    fun `match is null when the server fails, answers garbage or isn't set up`() =
        runTest {
            server.enqueue(status(500))
            server.enqueue(MockResponse.Builder().body(SuwayomiTestSupport.fixture("malformed.txt")).build())

            assertNull(service(server).match("42"))
            assertNull(service(server).match("42"))
            assertNull(service(FakeSourceSettings()).match("42"))
            assertNull(service(server).match("not a url"))
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `no Basic auth is sent without both a login and a password`() =
        runTest {
            server.enqueue(json("manga_reading.json"))
            server.enqueue(json("manga_reading.json"))

            service(settings(server = server, password = "")).match("42")
            service(settings(server = server, login = "")).match("42")

            assertNull(server.takeRequest().headers["Authorization"])
            assertNull(server.takeRequest().headers["Authorization"])
        }

    @Test
    fun `the server address is read on every call`() =
        runTest {
            server.enqueue(json("manga_reading.json"))
            val settings = FakeSourceSettings()
            val service = service(settings)

            assertThrows<TrackerException.NotConfigured> { service.refresh(tracked.copy(trackingUrl = "42")) }

            settings.values[TachideskApi.ADDRESS_TITLE] = baseUrl(server)

            assertEquals(6, service.refresh(tracked.copy(trackingUrl = "42")).totalChapters)
            assertEquals("/api/v1/manga/42/full", server.takeRequest().url.encodedPath)
        }

    @Test
    fun `refresh takes the server's progress and keeps the local track`() =
        runTest {
            server.enqueue(json("manga_completed.json"))

            val refreshed = service(server).refresh(tracked.copy(score = 0f, title = "Local title"))

            assertEquals("/api/v1/manga/42/full", server.takeRequest().url.encodedPath)
            assertEquals(
                tracked.copy(
                    title = "Local title",
                    lastChapterRead = 5f,
                    totalChapters = 6,
                    status = Suwayomi.COMPLETED,
                ),
                refreshed,
            )
        }

    @Test
    fun `update marks the server's chapters read up to the last read chapter and reads the entry back`() =
        runTest {
            server.enqueue(json("chapters.json"))
            server.enqueue(MockResponse.Builder().build())
            server.enqueue(json("manga_after_update.json"))

            val updated = service(server).update(tracked)

            val chapters = server.takeRequest()

            assertEquals("GET", chapters.method)
            assertEquals("/api/v1/manga/42/chapters", chapters.url.encodedPath)
            assertEquals(BASIC_AUTH, chapters.headers["Authorization"])
            val mark = server.takeRequest()

            assertEquals("PUT", mark.method)
            // Chapter 4 is the fifth chapter, after chapter 3.5.
            assertEquals("/api/v1/manga/42/chapter/5", mark.url.encodedPath)
            assertEquals(BASIC_AUTH, mark.headers["Authorization"])
            assertEquals("application/x-www-form-urlencoded", mark.headers["Content-Type"])
            assertEquals("markPrevRead=true&read=true", checkNotNull(mark.body).utf8())
            assertEquals("/api/v1/manga/42/full", server.takeRequest().url.encodedPath)
            assertEquals(
                tracked.copy(lastChapterRead = 4f, totalChapters = 6, status = Suwayomi.READING),
                updated,
            )
        }

    @Test
    fun `update with a fractional chapter marks that chapter`() =
        runTest {
            server.enqueue(json("chapters.json"))
            server.enqueue(MockResponse.Builder().build())
            server.enqueue(json("manga_after_update.json"))

            service(server).update(tracked.copy(lastChapterRead = 3.5f))

            server.takeRequest()

            assertEquals("/api/v1/manga/42/chapter/4", server.takeRequest().url.encodedPath)
        }

    @Test
    fun `update of a chapter the server doesn't have is NotFound and marks nothing`() {
        server.enqueue(json("chapters.json"))

        assertThrows<TrackerException.NotFound> {
            runTest { service(server).update(tracked.copy(lastChapterRead = 9f)) }
        }

        assertEquals(1, server.requestCount)
    }

    @Test
    fun `add marks the chapters read and keeps the local ids`() =
        runTest {
            server.enqueue(json("chapters.json"))
            server.enqueue(MockResponse.Builder().build())
            server.enqueue(json("manga_after_update.json"))

            val added = service(server).add(tracked.copy(status = 0, lastChapterRead = 1f))

            server.takeRequest()

            assertEquals("/api/v1/manga/42/chapter/1", server.takeRequest().url.encodedPath)
            assertEquals(7L, added.id)
            assertEquals(10L, added.workId)
            assertEquals(4f, added.lastChapterRead)
        }

    @Test
    fun `bind and search don't call the server`() =
        runTest {
            val service = service(server)

            assertEquals(tracked, service.bind(tracked))
            assertTrue(service.search("One-Punch Man").isEmpty())
            assertTrue(service.search(query = "One-Punch Man", novel = true).isEmpty())
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `a tracking URL that isn't a URL is NotFound`() {
        assertThrows<TrackerException.NotFound> {
            runTest { service(server).refresh(tracked.copy(trackingUrl = "/api/v1/manga/42")) }
        }

        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a 401 is Unauthorized`() {
        server.enqueue(status(401))

        assertThrows<TrackerException.Unauthorized> { runTest { service(server).refresh(tracked) } }
    }

    @Test
    fun `a failed PUT is an HTTP error`() {
        server.enqueue(json("chapters.json"))
        server.enqueue(status(500))

        val error = assertThrows<TrackerException.Http> { runTest { service(server).update(tracked) } }

        assertEquals(500, error.code)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `malformed JSON is InvalidResponse`() {
        server.enqueue(MockResponse.Builder().body(SuwayomiTestSupport.fixture("malformed.txt")).build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).refresh(tracked) } }
    }

    @Test
    fun `a server that never answers times out`() {
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

        assertThrows<InterruptedIOException> { runTest { service(server).refresh(tracked) } }
    }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val refresh = async(start = CoroutineStart.UNDISPATCHED) { service(server).refresh(tracked) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            refresh.cancel()
            refresh.join()

            assertTrue(refresh.isCancelled)
            assertThrows<CancellationException> { runBlocking { refresh.await() } }
        }

    @Test
    fun `the Basic login never shows in errors`() {
        server.enqueue(status(401))
        server.enqueue(status(500))
        server.enqueue(MockResponse.Builder().body(SuwayomiTestSupport.fixture("malformed.txt")).build())
        server.enqueue(json("chapters.json"))
        val service = service(server)
        val errors =
            listOf(
                assertThrows<TrackerException> { runTest { service.refresh(tracked) } },
                assertThrows<TrackerException> { runTest { service.refresh(tracked) } },
                assertThrows<TrackerException> { runTest { service.refresh(tracked) } },
                assertThrows<TrackerException> { runTest { service.update(tracked.copy(lastChapterRead = 9f)) } },
                assertThrows<TrackerException> {
                    runTest { service(FakeSourceSettings()).refresh(tracked.copy(trackingUrl = "42")) }
                },
            )

        errors.forEach { error ->
            val text = "$error ${error.cause?.message.orEmpty()}"

            assertFalse(text.contains(FAKE_PASSWORD), text)
            assertFalse(text.contains(LOGIN), text)
            assertFalse(text.contains(BASIC_AUTH.removePrefix("Basic ")), text)
        }
    }
}
