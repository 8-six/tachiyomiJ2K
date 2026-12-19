package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.bodyJson
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.json
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.service
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.status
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
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

class HikkaTest {
    private val server = MockWebServer()

    private val berserk =
        Track(
            syncId = TrackerIds.HIKKA,
            workId = 10L,
            title = "Berserk",
            trackingUrl = "https://hikka.io/manga/berserk-fb9fbd",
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
    fun `search posts J2K's filter and maps the results`() =
        runTest {
            server.enqueue(json("search.json"))

            val results = service(server).search("Berserk")

            val request = server.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/manga", request.url.encodedPath)
            assertEquals("1", request.url.queryParameter("page"))
            assertEquals("50", request.url.queryParameter("size"))
            assertEquals(FAKE_TOKEN, request.headers["auth"])
            assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
            assertEquals(
                """{"media_type":[],"status":[],"only_translated":false,"magazines":[],"genres":[],""" +
                    """"score":[0,10],"query":"Berserk","sort":["score:desc","scored_by:desc"]}""",
                request.bodyJson(),
            )
            assertEquals(2, results.size)
            val berserkResult = results.first()

            assertEquals(
                Track(
                    syncId = TrackerIds.HIKKA,
                    mediaId = stringToNumber("berserk-fb9fbd"),
                    title = "Берсерк",
                    totalChapters = 0,
                    score = 9.47f,
                    trackingUrl = "https://hikka.io/manga/berserk-fb9fbd",
                ),
                berserkResult.track,
            )
            assertEquals("https://cdn.hikka.io/content/manga/berserk-fb9fbd/cover.jpg", berserkResult.coverUrl)
            assertEquals("ongoing", berserkResult.publishingStatus)
            assertEquals("manga", berserkResult.publishingType)
            assertEquals(localDay(619_444_800L), berserkResult.startDate)
        }

    @Test
    fun `a search result with the user's entry carries its progress, and falls back to the English title`() =
        runTest {
            server.enqueue(json("search.json"))

            val vagabond = service(server).search("Vagabond")[1]

            assertEquals("Vagabond", vagabond.track.title)
            assertEquals(327, vagabond.track.totalChapters)
            assertEquals(Hikka.ON_HOLD, vagabond.track.status)
            assertEquals(120f, vagabond.track.lastChapterRead)
            assertEquals(8f, vagabond.track.score)
            assertEquals(1_705_320_000_000L, vagabond.track.startedReadingDate)
            assertEquals(0L, vagabond.track.finishedReadingDate)
            assertEquals("one shot", vagabond.publishingType)
            assertEquals("", vagabond.startDate)
        }

    @Test
    fun `bind takes the entry already in the user's list and sends it back`() =
        runTest {
            server.enqueue(json("manga_berserk.json"))
            server.enqueue(json("read_on_hold.json"))
            server.enqueue(json("read_on_hold.json"))
            server.enqueue(json("read_saved_on_hold.json"))

            val bound = service(server).bind(berserk)

            val manga = server.takeRequest()

            assertEquals("GET", manga.method)
            assertEquals("/manga/berserk-fb9fbd", manga.url.encodedPath)
            assertEquals("/read/manga/berserk-fb9fbd", server.takeRequest().url.encodedPath)
            assertEquals("GET", server.takeRequest().method)
            val save = server.takeRequest()

            assertEquals("PUT", save.method)
            assertEquals("/read/manga/berserk-fb9fbd", save.url.encodedPath)
            assertEquals(
                """{"note":"","chapters":42,"volumes":0,"rereads":2,"score":9,"status":"on_hold",""" +
                    """"start_date":1705320000,"end_date":null}""",
                save.bodyJson(),
            )
            assertEquals(Hikka.ON_HOLD, bound.status)
            assertEquals(42f, bound.lastChapterRead)
            assertEquals(9f, bound.score)
            assertEquals(1_705_320_000_000L, bound.startedReadingDate)
            assertEquals(0L, bound.finishedReadingDate)
            assertEquals(stringToNumber("berserk-fb9fbd"), bound.mediaId)
            assertNull(bound.libraryId)
            assertEquals(10L, bound.workId)
        }

    @Test
    fun `bind adds an entry the user's list lacks with its own progress and no score`() =
        runTest {
            server.enqueue(json("manga_berserk_unread.json"))
            server.enqueue(status(404))
            server.enqueue(status(404))
            server.enqueue(json("read_saved_reading.json"))

            val bound = service(server).bind(berserk.copy(lastChapterRead = 12f, score = 6f))

            repeat(3) { server.takeRequest() }
            val add = server.takeRequest()

            assertEquals("PUT", add.method)
            assertEquals(
                """{"note":"","chapters":12,"volumes":0,"rereads":0,"score":0,"status":"reading",""" +
                    """"start_date":null,"end_date":null}""",
                add.bodyJson(),
            )
            assertEquals(Hikka.READING, bound.status)
            assertEquals(12f, bound.lastChapterRead)
            assertEquals(0f, bound.score)
            assertEquals(stringToNumber("berserk-fb9fbd"), bound.mediaId)
        }

    @Test
    fun `add keeps the status and dates the new track info set`() =
        runTest {
            server.enqueue(status(404))
            server.enqueue(json("read_saved_completed.json"))
            val service = service(server)
            val info =
                NewTrackInfo(
                    isAllRead = true,
                    lastChapterRead = 364f,
                    firstReadAt = 1_705_320_000_000L,
                    lastReadAt = 1_708_430_400_000L,
                )

            val added = service.add(service.withNewTrackInfo(track = berserk.copy(score = 7f), info = info))

            server.takeRequest()
            assertEquals(
                """{"note":"","chapters":364,"volumes":0,"rereads":0,"score":0,"status":"completed",""" +
                    """"start_date":1705320000,"end_date":1708430400}""",
                server.takeRequest().bodyJson(),
            )
            assertEquals(Hikka.COMPLETED, added.status)
            assertEquals(1_708_430_400_000L, added.finishedReadingDate)
        }

    @Test
    fun `update completes a finished entry and returns what Hikka saved`() =
        runTest {
            server.enqueue(status(404))
            server.enqueue(json("read_saved_completed.json"))
            val track =
                berserk.copy(
                    status = Hikka.READING,
                    score = 10f,
                    lastChapterRead = 364.5f,
                    totalChapters = 364,
                    startedReadingDate = 1_705_320_000_123L,
                    finishedReadingDate = 1_708_430_400_000L,
                )

            val updated = service(server).update(track)

            val read = server.takeRequest()

            assertEquals("GET", read.method)
            assertEquals("/read/manga/berserk-fb9fbd", read.url.encodedPath)
            val save = server.takeRequest()

            assertEquals("PUT", save.method)
            assertEquals(
                """{"note":"","chapters":364,"volumes":0,"rereads":0,"score":10,"status":"completed",""" +
                    """"start_date":1705320000,"end_date":1708430400}""",
                save.bodyJson(),
            )
            assertEquals(Hikka.COMPLETED, updated.status)
            assertEquals(364f, updated.lastChapterRead)
            assertEquals(1_705_320_000_000L, updated.startedReadingDate)
            assertEquals(1_708_430_400_000L, updated.finishedReadingDate)
        }

    @Test
    fun `update keeps a local date Hikka didn't send back`() =
        runTest {
            server.enqueue(status(404))
            server.enqueue(json("read_saved_reading.json"))

            val updated =
                service(server).update(berserk.copy(lastChapterRead = 12f, startedReadingDate = 1_705_320_000_000L))

            assertEquals(1_705_320_000_000L, updated.startedReadingDate)
        }

    @Test
    fun `update moves a planned entry with progress to reading when asked`() =
        runTest {
            server.enqueue(status(404))
            server.enqueue(json("read_saved_reading.json"))

            service(server).update(
                track = berserk.copy(status = Hikka.PLAN_TO_READ, lastChapterRead = 12f),
                setToRead = true,
            )

            server.takeRequest()
            assertTrue(server.takeRequest().bodyJson().contains(""""status":"reading""""))
        }

    @Test
    fun `a first reread is sent as reading with one reread and read back as reading`() =
        runTest {
            server.enqueue(status(404))
            server.enqueue(json("read_saved_reading.json"))

            val updated = service(server).update(berserk.copy(status = Hikka.REREADING, lastChapterRead = 12f))

            server.takeRequest()
            val body = server.takeRequest().bodyJson()

            assertTrue(body.contains(""""rereads":1"""), body)
            assertTrue(body.contains(""""status":"reading""""), body)
            assertEquals(Hikka.READING, updated.status)
        }

    @Test
    fun `a planned entry is sent as planned`() =
        runTest {
            server.enqueue(status(404))
            server.enqueue(json("read_saved_reading.json"))

            service(server).update(berserk.copy(status = Hikka.PLAN_TO_READ))

            server.takeRequest()
            assertTrue(server.takeRequest().bodyJson().contains(""""status":"planned""""))
        }

    @Test
    fun `refresh reads the manga and the user's entry`() =
        runTest {
            server.enqueue(json("manga_berserk.json"))
            server.enqueue(json("read_on_hold.json"))

            val refreshed = service(server).refresh(berserk.copy(status = Hikka.READING, lastChapterRead = 1f))

            assertEquals(Hikka.ON_HOLD, refreshed.status)
            assertEquals(42f, refreshed.lastChapterRead)
            assertEquals(9f, refreshed.score)
            assertEquals(364, refreshed.totalChapters)
            assertEquals(1_705_320_000_000L, refreshed.startedReadingDate)
            assertEquals(0L, refreshed.finishedReadingDate)
            assertEquals(10L, refreshed.workId)
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `refresh of an entry no longer in the user's list is NotFound`() {
        server.enqueue(json("manga_berserk_unread.json"))
        server.enqueue(status(404))

        assertThrows<TrackerException.NotFound> { runTest { service(server).refresh(berserk) } }
    }

    @Test
    fun `a track without a Hikka slug is NotFound without a request`() {
        assertThrows<TrackerException.NotFound> {
            runTest { service(server).refresh(berserk.copy(trackingUrl = "")) }
        }

        assertEquals(0, server.requestCount)
    }

    @Test
    fun `remove deletes the user's entry`() =
        runTest {
            server.enqueue(status(200))

            assertTrue(service(server).removeFromService(berserk))
            val request = server.takeRequest()

            assertEquals("DELETE", request.method)
            assertEquals("/read/manga/berserk-fb9fbd", request.url.encodedPath)
            assertEquals(FAKE_TOKEN, request.headers["auth"])
        }

    @Test
    fun `remove reports false when Hikka refuses`() =
        runTest {
            server.enqueue(status(404))

            assertFalse(service(server).removeFromService(berserk))
        }

    @Test
    fun `a 401 is Unauthorized`() {
        server.enqueue(status(401))

        val error = assertThrows<TrackerException.Unauthorized> { runTest { service(server).refresh(berserk) } }

        assertEquals(TrackerIds.HIKKA, error.syncId)
    }

    @Test
    fun `any other failure of the entry lookup is not taken for a missing entry`() {
        server.enqueue(json("manga_berserk.json"))
        server.enqueue(status(500))

        val error = assertThrows<TrackerException.Http> { runTest { service(server).refresh(berserk) } }

        assertEquals(500, error.code)
    }

    @Test
    fun `a server that never answers times out`() {
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

        assertThrows<InterruptedIOException> { runTest { service(server).search("Berserk") } }
    }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val search = async(start = CoroutineStart.UNDISPATCHED) { service(server).search("Berserk") }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            search.cancel()
            search.join()

            assertTrue(search.isCancelled)
            assertThrows<CancellationException> { runBlocking { search.await() } }
        }

    @Test
    fun `malformed JSON is InvalidResponse`() {
        server.enqueue(MockResponse.Builder().body("""{"pagination": {"total": 1""").build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).search("Berserk") } }
    }

    @Test
    fun `an entry without its required fields is InvalidResponse`() {
        server.enqueue(json("manga_berserk.json"))
        server.enqueue(MockResponse.Builder().body("""{"reference": "x", "status": "reading"}""").build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).refresh(berserk) } }
    }

    @Test
    fun `a status Hikka added later is InvalidResponse`() {
        server.enqueue(json("manga_berserk_unread.json"))
        server.enqueue(json("read_unknown_status.json"))

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).refresh(berserk) } }
    }

    private fun localDay(epochSeconds: Long): String =
        Instant
            .ofEpochSecond(epochSeconds)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()
}
