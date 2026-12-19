package eu.kanade.tachiyomi.core.track.shikimori

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.bodyText
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.code
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.failureOf
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.json
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.take
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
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

class ShikimoriTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    private val baseUrl
        get() = server.url("/").toString().trimEnd('/')

    @BeforeEach
    fun setUp() {
        server.start()
        ShikimoriFixtures.logIn(store)
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `search asks for popular mangas and maps the results`() =
        runTest {
            server.enqueue(json("search_mangas.json"))

            val results = service().search("berserk")
            val request = take(server)

            assertEquals("GET", request.method)
            assertEquals("/api/mangas", request.url.encodedPath)
            assertEquals("popularity", request.url.queryParameter("order"))
            assertEquals("berserk", request.url.queryParameter("search"))
            assertEquals("20", request.url.queryParameter("limit"))
            assertEquals("Bearer ${ShikimoriFixtures.TOKEN}", request.headers["Authorization"])
            assertEquals(Shikimori.DEFAULT_USER_AGENT, request.headers["User-Agent"])

            assertEquals(2, results.size)

            val berserk = results.first()

            assertEquals(
                Track(
                    syncId = TrackerIds.SHIKIMORI,
                    mediaId = 2,
                    title = "Berserk",
                    totalChapters = 0,
                    trackingUrl = "$baseUrl/mangas/2-berserk",
                ),
                berserk.track,
            )
            assertEquals("$baseUrl/system/mangas/preview/2.jpg?1705000000", berserk.coverUrl)
            assertEquals("", berserk.summary)
            assertEquals("ongoing", berserk.publishingStatus)
            assertEquals("manga", berserk.publishingType)
            assertEquals("1989-08-25", berserk.startDate)
            assertEquals("", results[1].startDate)
            assertEquals(1, results[1].track.totalChapters)
        }

    @Test
    fun `the novel search is the manga search, Shikimori has no novels`() =
        runTest {
            server.enqueue(json("search_mangas.json"))

            val service = service()
            val results = service.search(query = "berserk", novel = true)
            val request = take(server)

            assertFalse(service.supportsNovels)
            assertEquals("/api/mangas", request.url.encodedPath)
            assertEquals(2, results.size)
        }

    @Test
    fun `bind takes the entry already in the list and posts it back`() =
        runTest {
            server.enqueue(json("manga.json"))
            server.enqueue(json("user_rates.json"))
            server.enqueue(json("user_rate.json"))

            val bound = service().bind(searchResult())
            val manga = take(server)
            val rates = take(server)
            val post = take(server)

            assertEquals("/api/mangas/2", manga.url.encodedPath)
            assertEquals("/api/v2/user_rates", rates.url.encodedPath)
            assertEquals(ShikimoriFixtures.USER_ID, rates.url.queryParameter("user_id"))
            assertEquals("2", rates.url.queryParameter("target_id"))
            assertEquals("Manga", rates.url.queryParameter("target_type"))
            assertEquals("POST", post.method)
            assertEquals("/api/v2/user_rates", post.url.encodedPath)
            assertEquals(userRatePayload(chapters = 120, score = 8, status = "watching"), post.bodyText())

            assertEquals(Shikimori.READING, bound.status)
            assertEquals(120f, bound.lastChapterRead)
            assertEquals(8f, bound.score)
            assertEquals(98_765L, bound.libraryId)
            assertEquals(2L, bound.mediaId)
        }

    @Test
    fun `bind adds a work that is not in the list with the default score and status`() =
        runTest {
            server.enqueue(json("manga.json"))
            server.enqueue(json("user_rates_empty.json"))
            server.enqueue(json("user_rate.json"))

            val service = service()
            val started =
                service.withNewTrackInfo(
                    track = searchResult(),
                    info = NewTrackInfo(isAllRead = false, lastChapterRead = 12f, firstReadAt = 0, lastReadAt = 0),
                )
            val bound = service.bind(started)

            take(server)
            take(server)

            val post = take(server)

            assertEquals(userRatePayload(chapters = 12, score = 0, status = "watching"), post.bodyText())
            assertEquals(Shikimori.DEFAULT_STATUS, bound.status)
            assertEquals(Shikimori.DEFAULT_SCORE, bound.score)
            assertNull(bound.libraryId)
        }

    @Test
    fun `add keeps the completed or planned status the library gave the new track`() =
        runTest {
            server.enqueue(json("user_rate.json"))
            server.enqueue(json("user_rate.json"))

            val service = service()
            val finished =
                service.withNewTrackInfo(
                    track = searchResult().copy(score = 7f),
                    info = NewTrackInfo(isAllRead = true, lastChapterRead = 374f, firstReadAt = 0, lastReadAt = 0),
                )
            val unread =
                service.withNewTrackInfo(
                    track = searchResult(),
                    info = NewTrackInfo(isAllRead = false, lastChapterRead = 0f, firstReadAt = 0, lastReadAt = 0),
                )

            assertEquals(Shikimori.COMPLETED, service.add(finished).status)
            assertEquals(userRatePayload(chapters = 374, score = 0, status = "completed"), take(server).bodyText())
            assertEquals(Shikimori.PLAN_TO_READ, service.add(unread).status)
            assertEquals(userRatePayload(chapters = 0, score = 0, status = "planned"), take(server).bodyText())
        }

    @Test
    fun `update posts the status, score and chapter`() =
        runTest {
            server.enqueue(json("user_rate.json"))

            val track =
                searchResult().copy(
                    status = Shikimori.ON_HOLD,
                    score = 6f,
                    lastChapterRead = 57.5f,
                    startedReadingDate = 1_700_000_000_000L,
                    finishedReadingDate = 1_710_000_000_000L,
                )
            val updated = service().update(track)

            // Shikimori has no reading dates: J2K's payload leaves them out.
            assertEquals(userRatePayload(chapters = 57, score = 6, status = "on_hold"), take(server).bodyText())
            assertEquals(track, updated)
        }

    @Test
    fun `update moves a planned track to reading and a finished one to completed`() =
        runTest {
            server.enqueue(json("user_rate.json"))
            server.enqueue(json("user_rate.json"))

            val service = service()
            val started =
                service.update(
                    track = searchResult().copy(status = Shikimori.PLAN_TO_READ, lastChapterRead = 3f),
                    setToRead = true,
                )
            val finished =
                service.update(
                    track =
                        searchResult()
                            .copy(status = Shikimori.DROPPED, lastChapterRead = 374f, totalChapters = 374),
                )

            assertEquals(Shikimori.READING, started.status)
            assertEquals(userRatePayload(chapters = 3, score = 0, status = "watching"), take(server).bodyText())
            assertEquals(Shikimori.COMPLETED, finished.status)
            assertEquals(userRatePayload(chapters = 374, score = 0, status = "completed"), take(server).bodyText())
        }

    @Test
    fun `refresh takes the user's entry and the chapter count`() =
        runTest {
            server.enqueue(json("manga.json"))
            server.enqueue(json("user_rates.json"))

            val local = searchResult().copy(id = 5, workId = 9, status = Shikimori.COMPLETED, score = 10f)
            val refreshed = service().refresh(local)

            assertEquals(
                local.copy(status = Shikimori.READING, score = 8f, lastChapterRead = 120f, totalChapters = 374),
                refreshed,
            )
        }

    @Test
    fun `refresh leaves a track that is not in the list as it is`() =
        runTest {
            server.enqueue(json("manga.json"))
            server.enqueue(json("user_rates_empty.json"))

            val local = searchResult().copy(status = Shikimori.DROPPED)

            assertEquals(local, service().refresh(local))
        }

    @Test
    fun `a work twice in the list is an invalid response`() =
        runTest {
            server.enqueue(json("manga.json"))
            server.enqueue(json("user_rates_duplicate.json"))

            failureOf<TrackerException.InvalidResponse> { service().refresh(searchResult()) }
        }

    @Test
    fun `remove deletes the user's entry`() =
        runTest {
            server.enqueue(json("user_rates.json"))
            server.enqueue(code(204))

            val service = service()

            assertTrue(service.canRemoveFromService)
            assertTrue(service.removeFromService(searchResult()))
            take(server)

            val delete = take(server)

            assertEquals("DELETE", delete.method)
            assertEquals("/api/v2/user_rates/98765", delete.url.encodedPath)
        }

    @Test
    fun `remove is false when the entry is missing or the tracker fails, as in J2K`() =
        runTest {
            server.enqueue(json("user_rates_empty.json"))
            server.enqueue(json("user_rates.json"))
            server.enqueue(code(500))

            val service = service()

            assertFalse(service.removeFromService(searchResult()))
            assertFalse(service.removeFromService(searchResult()))
            assertEquals(3, server.requestCount)
        }

    @Test
    fun `a 401 is unauthorized`() =
        runTest {
            server.enqueue(code(401))

            failureOf<TrackerException.Unauthorized> { service().search("berserk") }
        }

    @Test
    fun `any other failure is an http error with its code`() =
        runTest {
            server.enqueue(code(503))

            val error = failureOf<TrackerException.Http> { service().search("berserk") }

            assertEquals(503, error.code)
        }

    @Test
    fun `malformed json is an invalid response`() =
        runTest {
            server.enqueue(MockResponse.Builder().body("""[{"id": 2, "name": """).build())

            failureOf<TrackerException.InvalidResponse> { service().search("berserk") }
        }

    @Test
    fun `an entry with a status J2K doesn't know is an invalid response`() =
        runTest {
            server.enqueue(json("manga.json"))
            val rates = ShikimoriFixtures.read("user_rates.json").replace(oldValue = "watching", newValue = "abandoned")

            server.enqueue(MockResponse.Builder().body(rates).build())

            failureOf<TrackerException.InvalidResponse> { service().refresh(searchResult()) }
        }

    @Test
    fun `a server that never answers times out`() =
        runTest {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            failureOf<InterruptedIOException> { service().search("berserk") }
        }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            val search = async { service().search("berserk") }

            testScheduler.runCurrent()
            take(server)
            search.cancel()

            failureOf<CancellationException> { search.await() }
            assertTrue(search.isCancelled)
        }

    @Test
    fun `statuses map to J2K's names and the library's statuses`() {
        val service = service()

        assertEquals(listOf(1, 2, 3, 4, 5, 6), service.statuses)
        assertEquals(
            listOf(
                TrackStatusLabel.READING,
                TrackStatusLabel.COMPLETED,
                TrackStatusLabel.ON_HOLD,
                TrackStatusLabel.DROPPED,
                TrackStatusLabel.PLAN_TO_READ,
                TrackStatusLabel.REREADING,
            ),
            service.statuses.map(service::statusLabel),
        )
        assertEquals(
            listOf(
                TrackingStatus.READING,
                TrackingStatus.COMPLETED,
                TrackingStatus.ON_HOLD,
                TrackingStatus.DROPPED,
                TrackingStatus.PLANNED,
                TrackingStatus.REREADING,
            ),
            service.statuses.map(service::globalStatus),
        )
        assertNull(service.statusLabel(0))
        assertNull(service.globalStatus(0))
        assertEquals(
            listOf("watching", "completed", "on_hold", "dropped", "planned", "rewatching"),
            service.statuses.map(::toShikimoriStatus),
        )
        assertEquals(service.statuses, service.statuses.map { toTrackStatus(toShikimoriStatus(it)) })
        assertThrows<IllegalArgumentException> { toShikimoriStatus(0) }
        assertEquals(Shikimori.COMPLETED, service.completedStatus)
        assertEquals(Shikimori.READING, service.readingStatus)
        assertEquals(Shikimori.PLAN_TO_READ, service.planningStatus)
        assertEquals(Shikimori.ON_HOLD, service.onHoldStatus)
        assertEquals(Shikimori.DROPPED, service.droppedStatus)
        assertEquals(Shikimori.REREADING, service.rereadingStatus)
    }

    @Test
    fun `scores go from 0 to 10 and show as whole numbers`() {
        val service = service()

        assertEquals((0..10).map(Int::toString), service.scoreList())
        assertEquals(7f, service.indexToScore(7))
        assertEquals("7", service.displayScore(searchResult().copy(score = 7.6f)))
        assertEquals("0", service.displayScore(searchResult()))
        assertEquals("Shikimori", service.name)
        assertFalse(service.supportsReadingDates)
        assertFalse(service.supportsPrivateTracking)
    }

    private fun service(): Shikimori = ShikimoriFixtures.service(server = server, store = store)

    private fun searchResult(): Track =
        Track(
            syncId = TrackerIds.SHIKIMORI,
            mediaId = 2,
            title = "Berserk",
            trackingUrl = "$baseUrl/mangas/2-berserk",
        )

    private fun userRatePayload(
        chapters: Int,
        score: Int,
        status: String,
    ): String =
        """{"user_rate":{"user_id":"${ShikimoriFixtures.USER_ID}","target_id":2,"target_type":"Manga",""" +
            """"chapters":$chapters,"score":$score,"status":"$status"}}"""
}
