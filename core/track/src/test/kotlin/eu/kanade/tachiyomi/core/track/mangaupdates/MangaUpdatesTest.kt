package eu.kanade.tachiyomi.core.track.mangaupdates

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangaupdates.dto.Context
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import eu.kanade.tachiyomi.domain.library.TrackingStatus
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

class MangaUpdatesTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    private val boundTrack =
        Track(
            syncId = TrackerIds.MANGA_UPDATES,
            workId = WORK_ID,
            mediaId = SERIES_ID,
            title = "The Extra's Academy Survival Guide",
        )

    @BeforeEach
    fun startServer() {
        server.start()
    }

    @AfterEach
    fun stopServer() {
        server.close()
    }

    @Test
    fun `login keeps the user id and the session token and signs the next calls`() =
        runTest {
            val service = service()

            server.enqueue(json("login.json"))
            server.enqueue(json("list_item.json"))
            server.enqueue(json("rating.json"))

            service.login(username = "reader", password = FAKE_PASSWORD)
            service.refresh(boundTrack)

            val login = server.takeRequest()

            assertEquals("PUT", login.method)
            assertEquals("/v1/account/login", login.url.encodedPath)
            assertEquals(parse("""{"username":"reader","password":"$FAKE_PASSWORD"}"""), login.jsonBody())
            assertEquals("application/vnd.api+json; charset=utf-8", login.headers["Content-Type"])
            assertNull(login.headers["Authorization"])
            assertEquals("12345678901", store.values[TrackPreferenceKeys.username(TrackerIds.MANGA_UPDATES)])
            assertEquals(FAKE_TOKEN, store.values[TrackPreferenceKeys.password(TrackerIds.MANGA_UPDATES)])
            assertTrue(service.isLogged)
            assertEquals("Bearer $FAKE_TOKEN", server.takeRequest().headers["Authorization"])
            assertEquals("Bearer $FAKE_TOKEN", server.takeRequest().headers["Authorization"])
        }

    @Test
    fun `login without a session is an invalid response and keeps nothing`() {
        val service = service()

        server.enqueue(json("login_without_context.json"))

        assertFails<TrackerException.InvalidResponse> { service.login(username = "reader", password = FAKE_PASSWORD) }

        assertTrue(store.values.isEmpty())
        assertFalse(service.isLogged)
    }

    @Test
    fun `a refused login is unauthorized and keeps nothing`() {
        val service = service()

        server.enqueue(json(name = "login_refused.json", code = HTTP_UNAUTHORIZED))

        val error =
            assertFails<TrackerException.Unauthorized> {
                service.login(username = "reader", password = FAKE_PASSWORD)
            }

        assertFalse(FAKE_PASSWORD in error.message.orEmpty())
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `a stored session signs calls until logout`() =
        runTest {
            loggedIn()
            val service = service()

            repeat(times = 2) {
                server.enqueue(json("list_item.json"))
                server.enqueue(json("rating.json"))
            }

            service.refresh(boundTrack)
            service.logout()
            service.refresh(boundTrack)

            assertEquals("Bearer $FAKE_TOKEN", server.takeRequest().headers["Authorization"])
            assertEquals("Bearer $FAKE_TOKEN", server.takeRequest().headers["Authorization"])
            assertNull(server.takeRequest().headers["Authorization"])
            assertNull(server.takeRequest().headers["Authorization"])
            assertFalse(service.isLogged)
            assertTrue(store.values.isEmpty())
        }

    @Test
    fun `a rejected session is unauthorized without the token in the message`() {
        loggedIn()
        val service = service()

        server.enqueue(json(name = "login_refused.json", code = HTTP_UNAUTHORIZED))

        val error = assertFails<TrackerException.Unauthorized> { service.refresh(boundTrack) }

        assertEquals(TrackerIds.MANGA_UPDATES, error.syncId)
        assertFalse(FAKE_TOKEN in error.message.orEmpty())
        assertFalse(FAKE_TOKEN in error.toString())
    }

    @Test
    fun `the session never shows in the context's text`() {
        val context = Context(sessionToken = FAKE_TOKEN, uid = USER_ID)

        assertFalse(FAKE_TOKEN in context.toString())
        assertTrue(USER_ID.toString() in context.toString())
    }

    @Test
    fun `a server that never answers times out`() {
        val service = service()

        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

        assertFails<InterruptedIOException> { service.search("Solo Leveling") }
    }

    @Test
    fun `cancelling the coroutine cancels the call`() =
        runTest {
            // No short timeout: only the cancellation can end this call.
            val client =
                OkHttpClient
                    .Builder()
                    .readTimeout(LONG_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .build()
            val service = service(client)

            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            val search = async(start = CoroutineStart.UNDISPATCHED) { service.search("Solo Leveling") }

            server.takeRequest()
            val idle = CountDownLatch(1)

            client.dispatcher.idleCallback = Runnable { idle.countDown() }
            search.cancel()
            search.join()

            assertTrue(search.isCancelled)
            assertFails<CancellationException> { search.await() }
            assertTrue(idle.await(LONG_TIMEOUT_SECONDS, TimeUnit.SECONDS))
        }

    @Test
    fun `manga search leaves novels out and maps the records`() =
        runTest {
            val service = service()

            server.enqueue(json("search_manga.json"))

            val results = service.search("The Extra's Academy")

            val request = server.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/v1/series/search", request.url.encodedPath)
            assertEquals(
                parse("""{"search":"The Extra's Academy","filter_types":["drama cd","novel"]}"""),
                request.jsonBody(),
            )
            assertNull(request.headers["Authorization"])
            assertEquals(2, results.size)
            val first = results[0]

            assertEquals(TrackerIds.MANGA_UPDATES, first.track.syncId)
            assertEquals(SERIES_ID, first.track.mediaId)
            assertEquals("The Extra's Academy Survival Guide", first.track.title)
            assertEquals(0, first.track.totalChapters)
            assertEquals(
                "https://www.mangaupdates.com/series/ivsfx0e/the-extra-s-academy-survival-guide",
                first.track.trackingUrl,
            )
            assertEquals("https://cdn.mangaupdates.com/image/i538828.jpg", first.coverUrl)
            assertEquals(
                "Ed Rothstaylor is a third-rate villain in a game.\n\n" +
                    "Can Ed help the story progress & stay out of the limelight?",
                first.summary,
            )
            assertEquals("Manhwa", first.publishingType)
            assertEquals("2023", first.startDate)
            assertEquals("", first.publishingStatus)
            val second = results[1]

            assertEquals("", second.coverUrl)
            assertEquals("", second.summary)
            assertEquals("", second.publishingType)
            assertEquals("", second.startDate)
        }

    @Test
    fun `novel search asks for the Novel type only`() =
        runTest {
            val service = service()

            server.enqueue(json("search_novel.json"))

            val results = service.search(query = "A Will Eternal", novel = true)

            assertEquals(parse("""{"search":"A Will Eternal","type":["Novel"]}"""), server.takeRequest().jsonBody())
            assertEquals(listOf("A Will Eternal"), results.map { it.track.title })
            assertEquals("Novel", results.single().publishingType)
            assertEquals(
                "One Will to create oceans.\nOne Will to summon the mulberry fields.",
                results.single().summary,
            )
        }

    @Test
    fun `malformed json is an invalid response`() {
        val service = service()

        server.enqueue(json("malformed.txt"))

        assertFails<TrackerException.InvalidResponse> { service.search("The Extra") }
    }

    @Test
    fun `a search hit without its record is an invalid response`() {
        val service = service()

        server.enqueue(json("search_without_record.json"))

        assertFails<TrackerException.InvalidResponse> { service.search("Orphan") }
    }

    @Test
    fun `bind takes the list entry and rating of a series already in a list`() =
        runTest {
            loggedIn()
            val service = service()

            server.enqueue(json("list_item.json"))
            server.enqueue(json("rating.json"))
            server.enqueue(json("list_updated.json"))
            server.enqueue(json("list_updated.json"))

            val bound = service.bind(boundTrack.copy(lastChapterRead = 3f, score = 2f))

            assertEquals(MangaUpdates.ON_HOLD_LIST, bound.status)
            assertEquals(LISTED_CHAPTER, bound.lastChapterRead)
            assertEquals(LISTED_RATING, bound.score)
            assertEquals("/v1/lists/series/$SERIES_ID", server.takeRequest().url.encodedPath)
            assertEquals("/v1/series/$SERIES_ID/rating", server.takeRequest().url.encodedPath)
            val update = server.takeRequest()

            assertEquals("/v1/lists/series/update", update.url.encodedPath)
            assertEquals(
                parse("""[{"series":{"id":$SERIES_ID},"list_id":4,"status":{"chapter":57}}]"""),
                update.jsonBody(),
            )
            val rating = server.takeRequest()

            assertEquals("PUT", rating.method)
            assertEquals(parse("""{"rating":8.5}"""), rating.jsonBody())
        }

    @Test
    fun `bind adds a series that is in no list`() =
        runTest {
            loggedIn()
            val service = service()

            server.enqueue(json(name = "list_not_found.json", code = HTTP_NOT_FOUND))
            server.enqueue(json("list_updated.json"))
            val started =
                service.withNewTrackInfo(
                    track = boundTrack.copy(score = 6f),
                    info = NewTrackInfo(isAllRead = false, lastChapterRead = 0f, firstReadAt = 0L, lastReadAt = 0L),
                )

            val bound = service.bind(started)

            assertEquals(MangaUpdates.WISH_LIST, bound.status)
            assertEquals(0f, bound.score)
            server.takeRequest()
            val add = server.takeRequest()

            assertEquals("POST", add.method)
            assertEquals("/v1/lists/series", add.url.encodedPath)
            assertEquals(
                parse("""[{"series":{"id":$SERIES_ID},"list_id":1,"status":{"chapter":0}}]"""),
                add.jsonBody(),
            )
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `bind does not add when the session is rejected`() {
        loggedIn()
        val service = service()

        server.enqueue(json(name = "login_refused.json", code = HTTP_UNAUTHORIZED))

        assertFails<TrackerException.Unauthorized> { service.bind(boundTrack) }

        assertEquals(1, server.requestCount)
    }

    @Test
    fun `add keeps the list the library started it in, or falls back to the reading list`() =
        runTest {
            loggedIn()
            val service = service()

            server.enqueue(json("list_updated.json"))
            server.enqueue(json("list_updated.json"))
            val completed =
                service.withNewTrackInfo(
                    track = boundTrack.copy(score = 7f),
                    info = NewTrackInfo(isAllRead = true, lastChapterRead = 128f, firstReadAt = 1L, lastReadAt = 2L),
                )

            val added = service.add(completed)
            val fallback = service.add(boundTrack.copy(status = UNKNOWN_STATUS, lastChapterRead = 5f))

            assertEquals(MangaUpdates.COMPLETE_LIST, added.status)
            assertEquals(0f, added.score)
            assertEquals(MangaUpdates.READING_LIST, fallback.status)
            assertEquals(
                parse("""[{"series":{"id":$SERIES_ID},"list_id":2,"status":{"chapter":128}}]"""),
                server.takeRequest().jsonBody(),
            )
            assertEquals(
                parse("""[{"series":{"id":$SERIES_ID},"list_id":0,"status":{"chapter":5}}]"""),
                server.takeRequest().jsonBody(),
            )
        }

    @Test
    fun `update sends the list, the whole chapter and the rating, and no dates`() =
        runTest {
            loggedIn()
            val service = service()

            server.enqueue(json("list_updated.json"))
            server.enqueue(json("list_updated.json"))
            val track =
                boundTrack.copy(
                    status = MangaUpdates.READING_LIST,
                    lastChapterRead = 12.7f,
                    totalChapters = 12,
                    score = 7.5f,
                    startedReadingDate = 1_700_000_000_000L,
                    finishedReadingDate = 1_710_000_000_000L,
                )

            val updated = service.update(track)

            assertEquals(MangaUpdates.COMPLETE_LIST, updated.status)
            val list = server.takeRequest()

            assertEquals("/v1/lists/series/update", list.url.encodedPath)
            assertEquals(
                parse("""[{"series":{"id":$SERIES_ID},"list_id":2,"status":{"chapter":12}}]"""),
                list.jsonBody(),
            )
            val rating = server.takeRequest()

            assertEquals("PUT", rating.method)
            assertEquals("/v1/series/$SERIES_ID/rating", rating.url.encodedPath)
            assertEquals(parse("""{"rating":7.5}"""), rating.jsonBody())
        }

    @Test
    fun `update without a score deletes the rating and moves a wished series to reading`() =
        runTest {
            loggedIn()
            val service = service()

            server.enqueue(json("list_updated.json"))
            server.enqueue(json("list_updated.json"))

            val updated =
                service.update(
                    track = boundTrack.copy(status = MangaUpdates.WISH_LIST, lastChapterRead = 4f, totalChapters = 10),
                    setToRead = true,
                )

            assertEquals(MangaUpdates.READING_LIST, updated.status)
            assertEquals(
                parse("""[{"series":{"id":$SERIES_ID},"list_id":0,"status":{"chapter":4}}]"""),
                server.takeRequest().jsonBody(),
            )
            val rating = server.takeRequest()

            assertEquals("DELETE", rating.method)
            assertEquals("/v1/series/$SERIES_ID/rating", rating.url.encodedPath)
        }

    @Test
    fun `refresh takes the list, the chapter and the rating`() =
        runTest {
            loggedIn()
            val service = service()

            server.enqueue(json("list_item.json"))
            server.enqueue(json("rating.json"))

            val refreshed = service.refresh(boundTrack.copy(lastChapterRead = 1f, score = 3f))

            assertEquals(MangaUpdates.ON_HOLD_LIST, refreshed.status)
            assertEquals(LISTED_CHAPTER, refreshed.lastChapterRead)
            assertEquals(LISTED_RATING, refreshed.score)
            assertEquals("GET", server.takeRequest().method)
        }

    @Test
    fun `refresh keeps the score of an unrated series and reads a missing list as reading`() =
        runTest {
            loggedIn()
            val service = service()

            server.enqueue(json("list_item_without_list.json"))
            server.enqueue(json(name = "rating_not_found.json", code = HTTP_NOT_FOUND))

            val refreshed =
                service.refresh(boundTrack.copy(status = MangaUpdates.WISH_LIST, lastChapterRead = 9f, score = 3f))

            assertEquals(MangaUpdates.READING_LIST, refreshed.status)
            assertEquals(0f, refreshed.lastChapterRead)
            assertEquals(3f, refreshed.score)
        }

    @Test
    fun `remove deletes the series from the lists`() =
        runTest {
            loggedIn()
            val service = service()

            server.enqueue(json("list_updated.json"))

            assertTrue(service.canRemoveFromService)
            assertTrue(service.removeFromService(boundTrack))

            val request = server.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/v1/lists/series/delete", request.url.encodedPath)
            assertEquals(parse("[$SERIES_ID]"), request.jsonBody())
            assertEquals("Bearer $FAKE_TOKEN", request.headers["Authorization"])
        }

    @Test
    fun `statuses map to MangaUpdates' list names and the library's statuses`() {
        val service = service()

        assertEquals(
            listOf(
                MangaUpdates.READING_LIST,
                MangaUpdates.COMPLETE_LIST,
                MangaUpdates.ON_HOLD_LIST,
                MangaUpdates.UNFINISHED_LIST,
                MangaUpdates.WISH_LIST,
            ),
            service.statuses,
        )
        assertEquals(
            listOf(
                TrackStatusLabel.READING_LIST,
                TrackStatusLabel.COMPLETE_LIST,
                TrackStatusLabel.ON_HOLD_LIST,
                TrackStatusLabel.UNFINISHED_LIST,
                TrackStatusLabel.WISH_LIST,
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
            ),
            service.statuses.map(service::globalStatus),
        )
        assertNull(service.statusLabel(UNKNOWN_STATUS))
        assertNull(service.globalStatus(UNKNOWN_STATUS))
        assertEquals(MangaUpdates.COMPLETE_LIST, service.completedStatus)
        assertEquals(MangaUpdates.READING_LIST, service.readingStatus)
        assertEquals(MangaUpdates.WISH_LIST, service.planningStatus)
        assertEquals(MangaUpdates.ON_HOLD_LIST, service.onHoldStatus)
        assertEquals(MangaUpdates.UNFINISHED_LIST, service.droppedStatus)
        assertTrue(service.supportsNovels)
        assertFalse(service.supportsReadingDates)
        assertEquals("MangaUpdates", service.name)
    }

    @Test
    fun `scores run from none through tenths to ten`() {
        val service = service()
        val scores = service.scoreList()

        assertEquals(SCORE_COUNT, scores.size)
        assertEquals(listOf("-", "1.0", "1.1"), scores.take(3))
        assertEquals(listOf("9.8", "9.9", "10.0"), scores.takeLast(3))
        assertEquals(0f, service.indexToScore(0))
        assertEquals(1f, service.indexToScore(1))
        assertEquals(LISTED_RATING, service.indexToScore(scores.indexOf("8.5")))
        assertEquals(10f, service.indexToScore(scores.lastIndex))
        assertEquals("8.5", service.displayScore(boundTrack.copy(score = LISTED_RATING)))
        assertEquals("0.0", service.displayScore(boundTrack))
    }

    private fun service(client: OkHttpClient = TrackTestClients.client()): MangaUpdates =
        MangaUpdates(credentials = TrackCredentials(store), client = client, baseUrl = server.url("/").toString())

    private fun loggedIn() {
        TrackCredentials(store).saveCredentials(
            syncId = TrackerIds.MANGA_UPDATES,
            username = USER_ID.toString(),
            password = FAKE_TOKEN,
        )
    }

    private fun json(
        name: String,
        code: Int = HTTP_OK,
    ): MockResponse =
        MockResponse
            .Builder()
            .code(code)
            .setHeader(name = "Content-Type", value = "application/json")
            .body(checkNotNull(javaClass.getResource("/trackers/mangaupdates/$name")).readText())
            .build()

    private fun parse(text: String): JsonElement = Json.parseToJsonElement(text)

    private fun RecordedRequest.jsonBody(): JsonElement = parse(checkNotNull(body).utf8())

    private inline fun <reified T : Throwable> assertFails(noinline block: suspend () -> Unit): T =
        assertThrows<T> { runBlocking { block() } }

    private companion object {
        const val FAKE_TOKEN = "fake-token"
        const val FAKE_PASSWORD = "fake-password"
        const val USER_ID = 12_345_678_901L
        const val SERIES_ID = 41_254_648_118L
        const val WORK_ID = 42L
        const val LISTED_CHAPTER = 57f
        const val LISTED_RATING = 8.5f
        const val SCORE_COUNT = 92
        const val UNKNOWN_STATUS = 99
        const val HTTP_OK = 200
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_NOT_FOUND = 404
        const val LONG_TIMEOUT_SECONDS = 30L
    }
}
