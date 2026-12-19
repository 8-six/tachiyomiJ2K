package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.epochMillis
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.json
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.serve
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.service
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.status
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

class MyAnimeListTest {
    private val server = MockWebServer()

    private val monster = Track(syncId = TrackerIds.MYANIMELIST, workId = 10L, mediaId = 1L, title = "Monster")

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `search fetches the details of every result and keeps manga only`() =
        runTest {
            server.serve(
                "/v2/manga" to "search.json",
                "/v2/manga/1" to "manga_1.json",
                "/v2/manga/9115" to "manga_9115.json",
            )

            val results = service(server).search("Monster")

            assertEquals(1, results.size)
            val result = results.single()

            assertEquals(
                Track(
                    syncId = TrackerIds.MYANIMELIST,
                    mediaId = 1L,
                    title = "Monster",
                    totalChapters = 162,
                    trackingUrl = "https://myanimelist.net/manga/1",
                ),
                result.track,
            )
            assertEquals("https://cdn.myanimelist.net/images/manga/3/258224l.jpg", result.coverUrl)
            assertTrue(result.summary.startsWith("Kenzou Tenma"))
            assertEquals("finished", result.publishingStatus)
            assertEquals("manga", result.publishingType)
            assertEquals("1994-12-05", result.startDate)

            val requests = List(3) { server.takeRequest() }
            val search = requests.single { it.url.encodedPath == "/v2/manga" }

            assertEquals("Monster", search.url.queryParameter("q"))
            assertEquals("true", search.url.queryParameter("nsfw"))
            assertEquals("Bearer $FAKE_TOKEN", search.headers["Authorization"])
            val details = requests.single { it.url.encodedPath == "/v2/manga/1" }

            assertEquals(
                "id,title,synopsis,num_chapters,main_picture,status,media_type,start_date",
                details.url.queryParameter("fields"),
            )
        }

    @Test
    fun `novel search sends the same request and keeps light novels and novels only`() =
        runTest {
            server.serve(
                "/v2/manga" to "search.json",
                "/v2/manga/1" to "manga_1.json",
                "/v2/manga/9115" to "manga_9115.json",
            )
            val query = "Spice and Wolf ".repeat(n = 6)

            val results = service(server).search(query = query, novel = true)

            val result = results.single()

            assertEquals(9115L, result.track.mediaId)
            assertEquals("light novel", result.publishingType)
            assertEquals("currently publishing", result.publishingStatus)
            assertEquals("2006-02", result.startDate)
            assertEquals(0, result.track.totalChapters)
            val search = List(3) { server.takeRequest() }.single { it.url.encodedPath == "/v2/manga" }

            // MyAnimeList refuses queries over 64 characters.
            assertEquals(query.take(64), search.url.queryParameter("q"))
            assertEquals("true", search.url.queryParameter("nsfw"))
        }

    @Test
    fun `an id search fetches that entry whatever its type`() =
        runTest {
            server.enqueue(json("manga_9115.json"))

            val results = service(server).search(query = "id:9115", novel = false)

            assertEquals(listOf(9115L), results.map { it.track.mediaId })
            assertEquals("/v2/manga/9115", server.takeRequest().url.encodedPath)
        }

    @Test
    fun `a list search reads every page of the user's list and matches titles`() =
        runTest {
            server.serve { request ->
                when (request.url.encodedPath) {
                    "/v2/users/@me/mangalist" -> {
                        if (request.url.queryParameter("offset") ==
                            null
                        ) {
                            "mangalist_page1.json"
                        } else {
                            "mangalist_page2.json"
                        }
                    }

                    "/v2/manga/1" -> {
                        "manga_1.json"
                    }

                    "/v2/manga/9115" -> {
                        "manga_9115.json"
                    }

                    else -> {
                        null
                    }
                }
            }

            val results = service(server).search(query = "my:o", novel = true)

            assertEquals(listOf(1L, 9115L), results.map { it.track.mediaId })
            val pages = List(4) { server.takeRequest() }.filter { it.url.encodedPath == "/v2/users/@me/mangalist" }

            assertEquals(listOf(null, "250"), pages.map { it.url.queryParameter("offset") })
            assertEquals(listOf("250", "250"), pages.map { it.url.queryParameter("limit") })
            assertEquals("list_status{start_date,finish_date}", pages.first().url.queryParameter("fields"))
        }

    @Test
    fun `bind takes the entry already in the user's list and sends it back`() =
        runTest {
            server.enqueue(json("list_item_listed.json"))
            server.enqueue(json("list_status_on_hold.json"))

            val bound = service(server).bind(monster)

            val lookup = server.takeRequest()

            assertEquals("GET", lookup.method)
            assertEquals("/v2/manga/1", lookup.url.encodedPath)
            assertEquals("num_chapters,my_list_status{start_date,finish_date}", lookup.url.queryParameter("fields"))
            val update = server.takeRequest()

            assertEquals("PUT", update.method)
            assertEquals("/v2/manga/1/my_list_status", update.url.encodedPath)
            assertEquals(
                "status=on_hold&is_rereading=false&score=9.0&num_chapters_read=42&start_date=2024-01-15&finish_date=",
                update.body?.utf8(),
            )
            assertEquals(MyAnimeList.ON_HOLD, bound.status)
            assertEquals(42f, bound.lastChapterRead)
            assertEquals(9f, bound.score)
            assertEquals(162, bound.totalChapters)
            assertEquals(epochMillis("2024-01-15"), bound.startedReadingDate)
            assertEquals(0L, bound.finishedReadingDate)
            assertEquals(10L, bound.workId)
        }

    @Test
    fun `bind adds an entry the user's list lacks as reading with no score`() =
        runTest {
            server.enqueue(json("list_item_unlisted.json"))
            server.enqueue(json("list_status_reading.json"))

            val bound = service(server).bind(monster.copy(lastChapterRead = 12f, score = 6f))

            server.takeRequest()
            val add = server.takeRequest()

            assertEquals("PUT", add.method)
            assertEquals(
                "status=reading&is_rereading=false&score=0.0&num_chapters_read=12&start_date=&finish_date=",
                add.body?.utf8(),
            )
            assertEquals(MyAnimeList.READING, bound.status)
            assertEquals(162, bound.totalChapters)
            assertEquals(12f, bound.lastChapterRead)
        }

    @Test
    fun `add keeps the status the new track info set`() =
        runTest {
            server.enqueue(json("list_status_completed.json"))
            val service = service(server)
            val info = NewTrackInfo(isAllRead = true, lastChapterRead = 162f, firstReadAt = 0L, lastReadAt = 0L)

            service.add(service.withNewTrackInfo(track = monster, info = info))

            assertEquals(
                "status=completed&is_rereading=false&score=0.0&num_chapters_read=162&start_date=&finish_date=",
                server.takeRequest().body?.utf8(),
            )
        }

    @Test
    fun `update sends status, score, progress and dates and returns what MyAnimeList saved`() =
        runTest {
            server.enqueue(json("list_status_completed.json"))
            val track =
                monster.copy(
                    status = MyAnimeList.COMPLETED,
                    score = 8f,
                    lastChapterRead = 162.5f,
                    totalChapters = 162,
                    startedReadingDate = epochMillis("2024-01-15"),
                    finishedReadingDate = epochMillis("2024-02-20"),
                )

            val updated = service(server).update(track)

            val request = server.takeRequest()

            assertEquals("PUT", request.method)
            assertEquals("/v2/manga/1/my_list_status", request.url.encodedPath)
            assertEquals("application/x-www-form-urlencoded", request.headers["Content-Type"])
            assertEquals(
                "status=completed&is_rereading=false&score=8.0&num_chapters_read=162&start_date=2024-01-15" +
                    "&finish_date=2024-02-20",
                request.body?.utf8(),
            )
            assertEquals(MyAnimeList.COMPLETED, updated.status)
            assertEquals(162f, updated.lastChapterRead)
            assertEquals(epochMillis("2024-02-20"), updated.finishedReadingDate)
        }

    @Test
    fun `update moves a planned entry with progress to reading when asked`() =
        runTest {
            server.enqueue(json("list_status_reading.json"))

            service(server)
                .update(
                    track = monster.copy(status = MyAnimeList.PLAN_TO_READ, lastChapterRead = 12f),
                    setToRead = true,
                )

            assertTrue(checkNotNull(server.takeRequest().body).utf8().startsWith("status=reading&"))
        }

    @Test
    fun `a reread is sent as reading with the rereading flag and read back as rereading`() =
        runTest {
            server.enqueue(json("list_status_rereading.json"))

            val updated = service(server).update(monster.copy(status = MyAnimeList.REREADING, lastChapterRead = 20f))

            assertTrue(checkNotNull(server.takeRequest().body).utf8().startsWith("status=reading&is_rereading=true&"))
            assertEquals(MyAnimeList.REREADING, updated.status)
        }

    @Test
    fun `refresh reads the list entry and keeps a local date MyAnimeList lacks`() =
        runTest {
            server.enqueue(json("list_item_listed.json"))
            val finished = epochMillis("2024-02-01")

            val refreshed = service(server).refresh(monster.copy(finishedReadingDate = finished))

            assertEquals(MyAnimeList.ON_HOLD, refreshed.status)
            assertEquals(42f, refreshed.lastChapterRead)
            assertEquals(9f, refreshed.score)
            assertEquals(162, refreshed.totalChapters)
            assertEquals(epochMillis("2024-01-15"), refreshed.startedReadingDate)
            assertEquals(finished, refreshed.finishedReadingDate)
            assertEquals(1, server.requestCount)
        }

    @Test
    fun `refresh adds an entry that is no longer in the user's list`() =
        runTest {
            server.enqueue(json("list_item_unlisted.json"))
            server.enqueue(json("list_status_reading.json"))

            val refreshed = service(server).refresh(monster)

            assertEquals(MyAnimeList.READING, refreshed.status)
            server.takeRequest()
            assertEquals("PUT", server.takeRequest().method)
        }

    @Test
    fun `remove deletes the list entry`() =
        runTest {
            server.enqueue(status(200))

            assertTrue(service(server).removeFromService(monster))
            val request = server.takeRequest()

            assertEquals("DELETE", request.method)
            assertEquals("/v2/manga/1/my_list_status", request.url.encodedPath)
        }

    @Test
    fun `remove reports false when MyAnimeList refuses`() =
        runTest {
            server.enqueue(status(404))

            assertFalse(service(server).removeFromService(monster))
        }

    @Test
    fun `logged out calls identify the app by its client id`() =
        runTest {
            server.enqueue(json("manga_1.json"))

            service(server = server, store = FakeTrackStore()).search("id:1")

            val request = server.takeRequest()

            assertEquals(MyAnimeListApi.CLIENT_ID, request.headers["X-MAL-CLIENT-ID"])
            assertNull(request.headers["Authorization"])
        }

    @Test
    fun `a 401 is Unauthorized`() {
        server.enqueue(status(401))

        val error = assertThrows<TrackerException.Unauthorized> { runTest { service(server).refresh(monster) } }

        assertEquals(TrackerIds.MYANIMELIST, error.syncId)
    }

    @Test
    fun `a server that never answers times out`() {
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

        assertThrows<InterruptedIOException> { runTest { service(server).search("Monster") } }
    }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val search = async(start = CoroutineStart.UNDISPATCHED) { service(server).search("Monster") }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            search.cancel()
            search.join()

            assertTrue(search.isCancelled)
            assertThrows<CancellationException> { runBlocking { search.await() } }
        }

    @Test
    fun `malformed JSON is InvalidResponse`() {
        server.enqueue(MockResponse.Builder().body("""{"data": [{"node": """).build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).search("Monster") } }
    }

    @Test
    fun `a list entry without its status is InvalidResponse`() {
        server.enqueue(MockResponse.Builder().body("""{"id": 1, "title": "Monster", "my_list_status": {}}""").build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).refresh(monster) } }
    }
}
