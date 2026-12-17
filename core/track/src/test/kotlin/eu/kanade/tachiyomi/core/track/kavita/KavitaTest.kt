package eu.kanade.tachiyomi.core.track.kavita

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.FAKE_API_KEY
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.FakeSourceSettings
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.SERIES_ID
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.USER_AGENT
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.enqueueSeries
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.fixture
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.json
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.seriesUrl
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.service
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.settings
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.status
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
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

class KavitaTest {
    private val server = MockWebServer()

    private val other = MockWebServer()

    private val berserk by lazy {
        Track(syncId = TrackerIds.KAVITA, id = 5L, workId = 10L, title = "Berserk", trackingUrl = seriesUrl(server))
    }

    @BeforeEach
    fun setUp() {
        server.start()
        other.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
        other.close()
    }

    @Test
    fun `match trades the API key for a JWT and reads the series with it`() =
        runTest {
            server.enqueue(json("authenticate.json"))
            enqueueSeries(server)

            val result = checkNotNull(service(settings(server)).match(seriesUrl(server)))

            assertEquals(
                Track(
                    syncId = TrackerIds.KAVITA,
                    title = "Berserk",
                    lastChapterRead = 362f,
                    totalChapters = 364,
                    status = Kavita.READING,
                    trackingUrl = seriesUrl(server),
                ),
                result.track,
            )
            assertEquals("", result.coverUrl)
            assertEquals("", result.summary)
            val token = server.takeRequest()

            assertEquals("POST", token.method)
            assertEquals("/api/Plugin/authenticate", token.url.encodedPath)
            assertEquals(FAKE_API_KEY, token.url.queryParameter("apiKey"))
            assertEquals("Tachiyomi-Kavita", token.url.queryParameter("pluginName"))
            assertEquals("{}", token.body?.utf8())
            assertNull(token.headers["Authorization"])
            val series = server.takeRequest()

            assertEquals("GET", series.method)
            assertEquals("/api/Series/$SERIES_ID", series.url.encodedPath)
            assertAuthorized(series)
            val volumes = server.takeRequest()

            assertEquals("/api/Series/volumes", volumes.url.encodedPath)
            assertEquals("$SERIES_ID", volumes.url.queryParameter("seriesId"))
            assertAuthorized(volumes)
            val latest = server.takeRequest()

            assertEquals("/api/Tachiyomi/latest-chapter", latest.url.encodedPath)
            assertEquals("$SERIES_ID", latest.url.queryParameter("seriesId"))
            assertAuthorized(latest)
        }

    @Test
    fun `the JWT is fetched once for every request`() =
        runTest {
            val kavita = service(settings(server))

            server.enqueue(json("authenticate.json"))
            enqueueSeries(server)
            enqueueSeries(server, series = "series_completed.json")

            kavita.match(seriesUrl(server))
            val completed = checkNotNull(kavita.match(seriesUrl(server)))

            assertEquals(Kavita.COMPLETED, completed.track.status)
            assertEquals(7, server.requestCount)
            assertEquals(1, (1..7).count { server.takeRequest().url.encodedPath == "/api/Plugin/authenticate" })
        }

    @Test
    fun `each server gets its own JWT, and instances without settings or a token are skipped`() =
        runTest {
            MockWebServer().use { third ->
                third.start()
                val settings = settings(server, null, third)

                // The second instance has a URL but no key.
                settings.values[Kavita.sourceId(2) to Kavita.API_URL_KEY] = KavitaTestSupport.apiUrl(other)
                server.enqueue(json("authenticate.json"))
                third.enqueue(status(500))
                enqueueSeries(third)

                val result = checkNotNull(service(settings).match(seriesUrl(third)))

                assertEquals(Kavita.READING, result.track.status)
                assertEquals("/api/Plugin/authenticate", server.takeRequest().url.encodedPath)
                assertEquals(0, other.requestCount)
                assertEquals("/api/Plugin/authenticate", third.takeRequest().url.encodedPath)
                // The third server gave no token, so its requests go without one.
                assertNull(third.takeRequest().headers["Authorization"])
            }
        }

    @Test
    fun `requests go out without a token when no source is set up`() =
        runTest {
            enqueueSeries(server)

            service(FakeSourceSettings()).match(seriesUrl(server))

            val request = server.takeRequest()

            assertEquals("/api/Series/$SERIES_ID", request.url.encodedPath)
            assertNull(request.headers["Authorization"])
            assertEquals(USER_AGENT, request.headers["User-Agent"])
        }

    @Test
    fun `match is null when the series can't be read`() =
        runTest {
            server.enqueue(json("authenticate.json"))
            server.enqueue(status(404))

            assertNull(service(settings(server)).match(seriesUrl(server)))
        }

    @Test
    fun `match is null for a work URL that names no series`() =
        runTest {
            val kavita = service(settings(server))

            assertNull(kavita.match("not a url"))
            assertNull(kavita.match("${KavitaTestSupport.apiUrl(server)}/Series/berserk"))
        }

    @Test
    fun `add marks the chapters read and takes Kavita's progress back`() =
        runTest {
            server.enqueue(json("authenticate.json"))
            server.enqueue(status(200))
            enqueueSeries(server)

            val added = service(settings(server)).add(berserk.copy(lastChapterRead = 362f))

            assertEquals(
                berserk.copy(lastChapterRead = 362f, totalChapters = 364, status = Kavita.READING),
                added,
            )
            server.takeRequest()
            val mark = server.takeRequest()

            assertEquals("POST", mark.method)
            assertEquals("/api/Tachiyomi/mark-chapter-until-as-read", mark.url.encodedPath)
            assertEquals("$SERIES_ID", mark.url.queryParameter("seriesId"))
            assertEquals("362.0", mark.url.queryParameter("chapterNumber"))
            assertEquals("{}", mark.body?.utf8())
            assertAuthorized(mark)
            assertEquals("/api/Series/$SERIES_ID", server.takeRequest().url.encodedPath)
        }

    @Test
    fun `update sends the chapter read and keeps the local ids`() =
        runTest {
            server.enqueue(json("authenticate.json"))
            server.enqueue(status(200))
            enqueueSeries(server, series = "series_completed.json")
            val track = berserk.copy(lastChapterRead = 364.5f, status = Kavita.UNREAD, totalChapters = 300)

            val updated = service(settings(server)).update(track = track, setToRead = true)

            assertEquals(5L, updated.id)
            assertEquals(10L, updated.workId)
            assertEquals(Kavita.COMPLETED, updated.status)
            assertEquals(362f, updated.lastChapterRead)
            assertEquals(364, updated.totalChapters)
            server.takeRequest()
            val mark = server.takeRequest()

            assertEquals("364.5", mark.url.queryParameter("chapterNumber"))
        }

    @Test
    fun `a refused update is an HTTP error`() {
        server.enqueue(json("authenticate.json"))
        server.enqueue(status(500))

        val error = assertThrows<TrackerException.Http> { runTest { service(settings(server)).update(berserk) } }

        assertEquals(500, error.code)
    }

    @Test
    fun `bind keeps the track as it is, without a request`() =
        runTest {
            val kavita = service(settings(server))
            val listed = berserk.copy(lastChapterRead = 120f, status = Kavita.READING, totalChapters = 364)
            val new = berserk.copy(id = null)

            assertEquals(listed, kavita.bind(listed))
            assertEquals(new, kavita.bind(new))
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `search finds nothing, as Kavita can't be searched`() =
        runTest {
            val kavita = service(settings(server))

            assertTrue(kavita.search("Berserk").isEmpty())
            assertTrue(kavita.search(query = "Berserk", novel = true).isEmpty())
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `refresh takes the progress, status and chapters from Kavita`() =
        runTest {
            server.enqueue(json("authenticate.json"))
            server.enqueue(json("series_unread.json"))
            server.enqueue(json("volumes_only.json"))
            server.enqueue(status(204))

            val refreshed =
                service(settings(server)).refresh(berserk.copy(lastChapterRead = 3f, status = Kavita.READING))

            assertEquals(berserk.copy(lastChapterRead = 0f, status = Kavita.UNREAD, totalChapters = 4), refreshed)
        }

    @Test
    fun `a series cover is its thumbnail`() =
        runTest {
            server.enqueue(json("authenticate.json"))
            enqueueSeries(server, series = "series_unread.json")

            val result = checkNotNull(service(settings(server)).match(seriesUrl(server)))

            assertEquals("https://kavita.example.invalid/api/image/series-cover?seriesId=12", result.coverUrl)
            assertEquals(Kavita.UNREAD, result.track.status)
        }

    @Test
    fun `a refused JWT is Unauthorized`() {
        server.enqueue(json("authenticate.json"))
        server.enqueue(status(401))

        val error =
            assertThrows<TrackerException.Unauthorized> { runTest { service(settings(server)).refresh(berserk) } }

        assertFalse(FAKE_TOKEN in error.message.orEmpty())
        assertFalse(FAKE_API_KEY in error.message.orEmpty())
    }

    @Test
    fun `a refused JWT on the last chapter read is Unauthorized too`() {
        server.enqueue(json("authenticate.json"))
        server.enqueue(json("series.json"))
        server.enqueue(json("volumes.json"))
        server.enqueue(status(401))

        assertThrows<TrackerException.Unauthorized> { runTest { service(settings(server)).refresh(berserk) } }
    }

    @Test
    fun `refreshing a track whose URL names no series is NotFound`() {
        val track = berserk.copy(trackingUrl = "${KavitaTestSupport.apiUrl(server)}/Series/")

        assertThrows<TrackerException.NotFound> { runTest { service(settings(server)).refresh(track) } }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `malformed JSON is InvalidResponse`() {
        server.enqueue(json("authenticate.json"))
        server.enqueue(MockResponse.Builder().body(fixture("malformed.txt")).build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(settings(server)).refresh(berserk) } }
    }

    @Test
    fun `a server that never answers times out`() {
        server.enqueue(json("authenticate.json"))
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

        assertThrows<InterruptedIOException> { runTest { service(settings(server)).refresh(berserk) } }
    }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(json("authenticate.json"))
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val refresh = async(start = CoroutineStart.UNDISPATCHED) { service(settings(server)).refresh(berserk) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            refresh.cancel()
            refresh.join()

            assertTrue(refresh.isCancelled)
            assertThrows<CancellationException> { runBlocking { refresh.await() } }
        }

    @Test
    fun `a request cancelled while the JWT loads leaves the JWT to the next request`() =
        runTest(timeout = 5.seconds) {
            val kavita = service(settings(server))

            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val match = async(start = CoroutineStart.UNDISPATCHED) { kavita.refresh(berserk) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            match.cancel()
            match.join()

            assertTrue(match.isCancelled)
            server.enqueue(json("authenticate.json"))
            enqueueSeries(server)

            kavita.refresh(berserk)

            assertEquals("/api/Plugin/authenticate", server.takeRequest().url.encodedPath)
            assertAuthorized(server.takeRequest())
        }

    @Test
    fun `logging out forgets the JWTs, so new source settings are read`() =
        runTest {
            val settings = settings(server)
            val kavita = service(settings)

            server.enqueue(json("authenticate.json"))
            enqueueSeries(server)
            kavita.match(seriesUrl(server))
            kavita.logout()
            kavita.loginNoop()
            settings.values.clear()
            enqueueSeries(server)

            kavita.match(seriesUrl(server))

            repeat(times = 4) { server.takeRequest() }
            assertNull(server.takeRequest().headers["Authorization"])
        }

    private fun assertAuthorized(request: RecordedRequest) {
        assertEquals("Bearer $FAKE_TOKEN", request.headers["Authorization"])
        assertEquals(USER_AGENT, request.headers["User-Agent"])
    }
}
