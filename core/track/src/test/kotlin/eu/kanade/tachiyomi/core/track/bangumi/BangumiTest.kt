package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.USER_AGENT
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.json
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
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

class BangumiTest {
    private val env = BangumiTestEnvironment()

    private val bangumi = env.bangumi

    private val track =
        Track(
            syncId = TrackerIds.BANGUMI,
            workId = 7,
            mediaId = 12_345,
            title = "进击的巨人",
            lastChapterRead = 12f,
            score = 7f,
            status = Bangumi.READING,
            trackingUrl = "https://bangumi.tv/subject/12345",
        )

    @BeforeEach
    fun setUp() {
        env.logIn()
    }

    @AfterEach
    fun tearDown() {
        env.close()
    }

    @Test
    fun `search posts J2K's payload and keeps only manga`() =
        runTest {
            env.enqueueFixture("search.json")

            val results = bangumi.search("进击的巨人")
            val request = env.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/v0/search/subjects", request.url.encodedPath)
            assertEquals("20", request.url.queryParameter("limit"))
            assertEquals("Bearer $FAKE_TOKEN", request.headers["Authorization"])
            assertEquals(USER_AGENT, request.headers["User-Agent"])
            assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
            assertEquals(
                Json.parseToJsonElement("""{"keyword":"进击的巨人","sort":"match","filter":{"type":[1]}}"""),
                request.json(),
            )

            assertEquals(listOf(12_345L, 67_890L), results.map { it.track.mediaId })

            val first = results.first()

            assertEquals("进击的巨人", first.track.title)
            assertEquals(TrackerIds.BANGUMI, first.track.syncId)
            assertEquals(8.1f, first.track.score)
            assertEquals(139, first.track.totalChapters)
            assertEquals("https://bangumi.tv/subject/12345", first.track.trackingUrl)
            assertEquals("https://lain.bgm.tv/r/400/pic/cover/l/5e/3c/12345_Ab1cD.jpg", first.coverUrl)
            assertEquals("作品原名：進撃の巨人\n在一个被巨人支配的世界里，人类躲在高墙之后。", first.summary)
            assertEquals("2009-03-17", first.startDate)

            val untranslated = results.last()

            assertEquals("Original Title Only", untranslated.track.title)
            assertEquals("A doujin anthology.", untranslated.summary)
            assertEquals("", untranslated.startDate)
        }

    @Test
    fun `Bangumi has no novels, so a novel search is the manga search`() =
        runTest {
            env.enqueueFixture("search.json")

            assertFalse(bangumi.supportsNovels)

            bangumi.search(query = "凉宫春日", novel = true)

            assertEquals(
                Json.parseToJsonElement("""{"keyword":"凉宫春日","sort":"match","filter":{"type":[1]}}"""),
                env.takeRequest().json(),
            )
        }

    @Test
    fun `bind takes the user's progress when the subject is already collected`() =
        runTest {
            env.enqueueFixture("collection.json")
            env.enqueue(body = "")

            val bound = bangumi.bind(track.copy(status = 0, lastChapterRead = 0f, score = 0f))

            val status = env.takeRequest()

            assertEquals("GET", status.method)
            assertEquals("/v0/users/tachi_tester/collections/12345", status.url.encodedPath)
            assertEquals("no-cache", status.headers["Cache-Control"])

            val save = env.takeRequest()

            assertEquals("POST", save.method)
            assertEquals("/v0/users/-/collections/12345", save.url.encodedPath)
            assertEquals(
                Json.parseToJsonElement("""{"type":4,"rate":8,"ep_status":80,"private":true}"""),
                save.json(),
            )

            assertEquals(Bangumi.ON_HOLD, bound.status)
            assertEquals(80f, bound.lastChapterRead)
            assertEquals(8f, bound.score)
            assertEquals(139, bound.totalChapters)
            assertTrue(bound.isPrivate)
        }

    @Test
    fun `bind adds a subject that isn't collected yet with J2K's defaults`() =
        runTest {
            env.enqueue(body = """{"title":"Not Found","description":"subject is not collected by user"}""", code = 404)
            env.enqueue(body = "")

            val bound = bangumi.bind(track.copy(status = 0, score = 8.1f))

            assertEquals("/v0/users/tachi_tester/collections/12345", env.takeRequest().url.encodedPath)
            assertEquals(
                Json.parseToJsonElement("""{"type":3,"rate":0,"ep_status":12,"private":false}"""),
                env.takeRequest().json(),
            )
            assertEquals(Bangumi.DEFAULT_STATUS, bound.status)
            assertEquals(0f, bound.score)
        }

    @Test
    fun `add keeps the completed or planning status the library started the track with`() =
        runTest {
            env.enqueue(body = "")
            env.enqueue(body = "")

            val allRead = NewTrackInfo(isAllRead = true, lastChapterRead = 139f, firstReadAt = 1, lastReadAt = 2)
            val unread = NewTrackInfo(isAllRead = false, lastChapterRead = 0f, firstReadAt = 0, lastReadAt = 0)

            val completed = bangumi.add(bangumi.withNewTrackInfo(track = track.copy(status = 0), info = allRead))
            val planned = bangumi.add(bangumi.withNewTrackInfo(track = track.copy(status = 0), info = unread))

            assertEquals(Bangumi.COMPLETED, completed.status)
            assertEquals(Bangumi.PLAN_TO_READ, planned.status)
            assertEquals(
                Json.parseToJsonElement("""{"type":2,"rate":0,"ep_status":139,"private":false}"""),
                env.takeRequest().json(),
            )
            assertEquals(
                Json.parseToJsonElement("""{"type":1,"rate":0,"ep_status":0,"private":false}"""),
                env.takeRequest().json(),
            )
        }

    @Test
    fun `update posts status, score, chapter and privacy, and no dates`() =
        runTest {
            env.enqueue(body = "")

            val dated = track.copy(score = 12f, isPrivate = true, startedReadingDate = 1, finishedReadingDate = 2)

            bangumi.update(dated)

            val request = env.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/v0/users/-/collections/12345", request.url.encodedPath)
            assertEquals(
                Json.parseToJsonElement("""{"type":3,"rate":10,"ep_status":12,"private":true}"""),
                request.json(),
            )
            assertFalse(bangumi.supportsReadingDates)
        }

    @Test
    fun `update moves the status on with reading`() =
        runTest {
            env.enqueue(body = "")
            env.enqueue(body = "")

            val started = bangumi.update(track.copy(status = Bangumi.PLAN_TO_READ), setToRead = true)
            val finished = bangumi.update(track.copy(lastChapterRead = 139f, totalChapters = 139))

            assertEquals(Bangumi.READING, started.status)
            assertEquals(Bangumi.COMPLETED, finished.status)
            assertEquals(Bangumi.READING, env.takeRequest().json().typeOf())
            assertEquals(Bangumi.COMPLETED, env.takeRequest().json().typeOf())
        }

    @Test
    fun `refresh reads the collection entry`() =
        runTest {
            env.enqueueFixture("collection.json")

            val refreshed = bangumi.refresh(track)

            assertEquals("/v0/users/tachi_tester/collections/12345", env.takeRequest().url.encodedPath)
            assertEquals(
                track.copy(status = 4, lastChapterRead = 80f, score = 8f, totalChapters = 139, isPrivate = true),
                refreshed,
            )
        }

    @Test
    fun `refresh of a subject that isn't collected is not found`() =
        runTest {
            env.enqueue(body = "{}", code = 404)

            assertThrows<TrackerException.NotFound> { bangumi.refresh(track) }
        }

    @Test
    fun `a 401 is unauthorized`() =
        runTest {
            env.enqueue(body = """{"title":"Unauthorized"}""", code = 401)

            val error = assertThrows<TrackerException.Unauthorized> { bangumi.refresh(track) }

            assertEquals(TrackerIds.BANGUMI, error.syncId)
        }

    @Test
    fun `another error status is an HTTP error`() =
        runTest {
            env.enqueue(body = "{}", code = 503)

            val error = assertThrows<TrackerException.Http> { bangumi.search("进击的巨人") }

            assertEquals(503, error.code)
        }

    @Test
    fun `malformed JSON is an invalid response`() =
        runTest {
            env.enqueue(body = """{"data":[{"id":""")

            assertThrows<TrackerException.InvalidResponse> { bangumi.search("进击的巨人") }
        }

    @Test
    fun `an undocumented collection type is an invalid response`() =
        runTest {
            env.enqueue(body = fixture("collection.json").replace(oldValue = "\"type\": 4", newValue = "\"type\": 9"))

            assertThrows<TrackerException.InvalidResponse> { bangumi.refresh(track) }
        }

    @Test
    fun `a server that never answers times out`() =
        runTest {
            env.server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            assertThrows<InterruptedIOException> { bangumi.search("进击的巨人") }
        }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest {
            env.server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            // Undispatched, so the call is enqueued before the test waits for it.
            val search = async(start = CoroutineStart.UNDISPATCHED) { bangumi.search("进击的巨人") }

            env.takeRequest()
            search.cancel()

            assertThrows<CancellationException> { search.await() }
            assertTrue(search.isCancelled)
        }

    @Test
    fun `statuses keep J2K's ids, order and labels`() {
        assertEquals(listOf(3, 2, 4, 5, 1), bangumi.statuses)
        assertEquals(
            listOf(
                TrackStatusLabel.READING,
                TrackStatusLabel.COMPLETED,
                TrackStatusLabel.ON_HOLD,
                TrackStatusLabel.DROPPED,
                TrackStatusLabel.PLAN_TO_READ,
            ),
            bangumi.statuses.map(bangumi::statusLabel),
        )
        assertEquals(
            listOf(
                TrackingStatus.READING,
                TrackingStatus.COMPLETED,
                TrackingStatus.ON_HOLD,
                TrackingStatus.DROPPED,
                TrackingStatus.PLANNED,
            ),
            bangumi.statuses.map(bangumi::globalStatus),
        )
        assertNull(bangumi.statusLabel(0))
        assertNull(bangumi.globalStatus(0))
        assertEquals(Bangumi.COMPLETED, bangumi.completedStatus)
        assertEquals(Bangumi.READING, bangumi.readingStatus)
        assertEquals(Bangumi.PLAN_TO_READ, bangumi.planningStatus)
        assertEquals(Bangumi.ON_HOLD, bangumi.onHoldStatus)
        assertEquals(Bangumi.DROPPED, bangumi.droppedStatus)
        assertTrue(bangumi.supportsPrivateTracking)
        assertFalse(bangumi.canRemoveFromService)
    }

    @Test
    fun `scores run from 0 to 10 and show as whole numbers`() {
        assertEquals((0..10).map(Int::toString), bangumi.scoreList())
        assertEquals(7f, bangumi.indexToScore(7))
        assertEquals("8", bangumi.displayScore(track.copy(score = 8.6f)))
        assertEquals("0", bangumi.displayScore(track.copy(score = 0f)))
    }

    @Test
    fun `an unknown status is refused before any request`() =
        runTest {
            assertThrows<IllegalArgumentException> { bangumi.update(track.copy(status = 0)) }

            assertEquals(0, env.server.requestCount)
        }

    private fun JsonElement.typeOf(): Int = jsonObject.getValue("type").jsonPrimitive.int

    private fun fixture(name: String): String = BangumiTestEnvironment.fixture(name)
}
