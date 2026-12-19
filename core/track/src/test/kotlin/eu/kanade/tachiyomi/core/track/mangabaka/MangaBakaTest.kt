package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.USER_AGENT
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.epochMillis
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.json
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.service
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.status
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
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

class MangaBakaTest {
    private val server = MockWebServer()

    private val onePiece = Track(syncId = TrackerIds.MANGABAKA, workId = 10L, mediaId = 377L, title = "One Piece")

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `search leaves novels out, goes out unsigned and maps the results`() =
        runTest {
            server.enqueue(json("search.json"))

            val results = service(server).search("one piece")

            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/v1/series/search", request.url.encodedPath)
            assertEquals("one piece", request.url.queryParameter("q"))
            assertEquals("novel", request.url.queryParameter("type_not"))
            assertNull(request.headers["Authorization"])
            assertEquals(USER_AGENT, request.headers["User-Agent"])
            assertEquals(2, results.size)
            val onePieceResult = results.first()

            assertEquals(
                Track(
                    syncId = TrackerIds.MANGABAKA,
                    mediaId = 377L,
                    title = "ONE PIECE",
                    score = 89.46f,
                    trackingUrl = "https://mangabaka.org/377",
                ),
                onePieceResult.track,
            )
            assertTrue(onePieceResult.coverUrl.startsWith("https://cdn.mangabaka.dev/imgproxy/plain/x250@1/"))
            assertTrue(onePieceResult.summary.startsWith("As a child, Monkey D. Luffy"))
            assertTrue(onePieceResult.summary.endsWith("*Source: VIZ Media, Vol. 1*"))
            assertEquals("releasing", onePieceResult.publishingStatus)
            assertEquals("Manga", onePieceResult.publishingType)
            assertEquals("1997-07-22", onePieceResult.startDate)
            val dice = results.last()

            // The English title wins; without a 250 pixel cover the largest is taken.
            assertEquals("DICE", dice.track.title)
            assertEquals(70.45f, dice.track.score)
            assertTrue(dice.coverUrl.startsWith("https://images.mangabaka.dev/"))
            assertEquals("Manhwa", dice.publishingType)
            assertEquals("completed", dice.publishingStatus)
        }

    @Test
    fun `MangaBaka tracks no novels, so a novel search is the manga search`() =
        runTest {
            server.enqueue(json("search.json"))
            val service = service(server)

            service.search(query = "one piece", novel = true)

            assertFalse(service.supportsNovels)
            assertEquals("novel", server.takeRequest().url.queryParameter("type_not"))
        }

    @Test
    fun `an id search fetches that series`() =
        runTest {
            server.enqueue(json("series_377.json"))

            val results = service(server).search("id:377")

            assertEquals(listOf(377L), results.map { it.track.mediaId })
            val request = server.takeRequest()

            assertEquals("/v1/series/377", request.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", request.headers["Authorization"])
        }

    @Test
    fun `an id search for a series MangaBaka lacks finds nothing`() =
        runTest {
            server.enqueue(status(404))

            assertEquals(emptyList<Any>(), service(server).search("id:999999"))
        }

    @Test
    fun `an id prefix without a number is a title search`() =
        runTest {
            server.enqueue(json("search.json"))

            service(server).search("id:one")

            val request = server.takeRequest()

            assertEquals("/v1/series/search", request.url.encodedPath)
            assertEquals("id:one", request.url.queryParameter("q"))
        }

    @Test
    fun `bind takes the entry already in the user's library and sends it back`() =
        runTest {
            server.enqueue(json("library_377.json"))
            server.enqueue(json("series_377.json"))
            server.enqueue(json("library_created.json"))

            val bound = service(server).bind(onePiece)

            val entry = server.takeRequest()

            assertEquals("GET", entry.method)
            assertEquals("/v1/my/library/377", entry.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", entry.headers["Authorization"])
            assertEquals("/v1/series/377", server.takeRequest().url.encodedPath)
            val update = server.takeRequest()

            assertEquals("PUT", update.method)
            assertEquals("/v1/my/library/377", update.url.encodedPath)
            assertEquals(
                """{"state":"paused","is_private":true,"progress_chapter":1100.5,"rating":85,""" +
                    """"start_date":"2024-01-15","finish_date":null}""",
                update.body?.utf8(),
            )
            assertEquals(
                onePiece.copy(
                    title = "ONE PIECE",
                    status = MangaBaka.PAUSED,
                    score = 85f,
                    lastChapterRead = 1100.5f,
                    startedReadingDate = epochMillis("2024-01-15"),
                    isPrivate = true,
                ),
                bound,
            )
        }

    @Test
    fun `bind adds a series the user's library lacks as reading with no score`() =
        runTest {
            server.enqueue(status(404))
            server.enqueue(json("library_created.json"))

            val bound = service(server).bind(onePiece.copy(lastChapterRead = 12f, score = 60f))

            assertEquals("/v1/my/library/377", server.takeRequest().url.encodedPath)
            val add = server.takeRequest()

            assertEquals("POST", add.method)
            assertEquals("/v1/my/library/377", add.url.encodedPath)
            assertEquals("application/json; charset=utf-8", add.headers["Content-Type"])
            assertEquals("""{"is_private":false,"state":"reading","progress_chapter":12.0}""", add.body?.utf8())
            assertEquals(MangaBaka.READING, bound.status)
            assertEquals(0f, bound.score)
            assertEquals(12f, bound.lastChapterRead)
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `add keeps the status and dates the new track info set`() =
        runTest {
            server.enqueue(json("library_created.json"))
            val service = service(server)
            val info =
                NewTrackInfo(
                    isAllRead = true,
                    lastChapterRead = 1196f,
                    firstReadAt = epochMillis("2023-03-01"),
                    lastReadAt = epochMillis("2024-02-20") + TimeUnit.HOURS.toMillis(20),
                )

            val added = service.add(service.withNewTrackInfo(track = onePiece.copy(isPrivate = true), info = info))

            assertEquals(
                """{"is_private":true,"state":"completed","progress_chapter":1196.0,""" +
                    """"start_date":"2023-03-01","finish_date":"2024-02-20"}""",
                server.takeRequest().body?.utf8(),
            )
            assertEquals(MangaBaka.COMPLETED, added.status)
        }

    @Test
    fun `update sends status, privacy, progress, score and dates`() =
        runTest {
            server.enqueue(json("library_created.json"))
            val track =
                onePiece.copy(
                    status = MangaBaka.REREADING,
                    score = 92f,
                    lastChapterRead = 300f,
                    startedReadingDate = epochMillis("2024-01-15"),
                    finishedReadingDate = epochMillis("2024-02-20"),
                    isPrivate = true,
                )

            val updated = service(server).update(track)

            val request = server.takeRequest()

            assertEquals("PUT", request.method)
            assertEquals("/v1/my/library/377", request.url.encodedPath)
            assertEquals("application/json; charset=utf-8", request.headers["Content-Type"])
            assertEquals(USER_AGENT, request.headers["User-Agent"])
            assertEquals(
                """{"state":"rereading","is_private":true,"progress_chapter":300.0,"rating":92,""" +
                    """"start_date":"2024-01-15","finish_date":"2024-02-20"}""",
                request.body?.utf8(),
            )
            assertEquals(track, updated)
        }

    @Test
    fun `update clears what the track lacks`() =
        runTest {
            server.enqueue(json("library_created.json"))

            service(server).update(onePiece.copy(status = MangaBaka.CONSIDERING))

            assertEquals(
                """{"state":"considering","is_private":false,"progress_chapter":null,"rating":null,""" +
                    """"start_date":null,"finish_date":null}""",
                server.takeRequest().body?.utf8(),
            )
        }

    @Test
    fun `update caps the rating at 100`() =
        runTest {
            server.enqueue(json("library_created.json"))

            service(server).update(onePiece.copy(status = MangaBaka.READING, score = 150f))

            assertTrue(server.takeRequest().bodyText().contains(""""rating":100,"""))
        }

    @Test
    fun `update completes an entry whose last chapter is read`() =
        runTest {
            server.enqueue(json("library_created.json"))

            val updated =
                service(server).update(
                    onePiece.copy(status = MangaBaka.READING, lastChapterRead = 1196f, totalChapters = 1196),
                )

            assertEquals(MangaBaka.COMPLETED, updated.status)
            assertTrue(server.takeRequest().bodyText().startsWith("""{"state":"completed","""))
        }

    @Test
    fun `update moves a planned entry with progress to reading when asked`() =
        runTest {
            server.enqueue(json("library_created.json"))

            val updated =
                service(server).update(
                    track = onePiece.copy(status = MangaBaka.PLAN_TO_READ, lastChapterRead = 12f),
                    setToRead = true,
                )

            assertEquals(MangaBaka.READING, updated.status)
            assertTrue(server.takeRequest().bodyText().startsWith("""{"state":"reading","""))
        }

    @Test
    fun `refresh reads the library entry and the series title`() =
        runTest {
            server.enqueue(json("library_377_completed.json"))
            server.enqueue(json("series_377.json"))

            val refreshed = service(server).refresh(onePiece.copy(score = 40f, isPrivate = true))

            assertEquals(
                onePiece.copy(
                    title = "ONE PIECE",
                    status = MangaBaka.COMPLETED,
                    score = 0f,
                    lastChapterRead = 1196f,
                    startedReadingDate = epochMillis("2023-03-01"),
                    finishedReadingDate = epochMillis("2024-02-20"),
                    isPrivate = false,
                ),
                refreshed,
            )
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `refresh of a series not in the library is NotFound`() {
        server.enqueue(status(404))

        val error = assertThrows<TrackerException.NotFound> { runTest { service(server).refresh(onePiece) } }

        assertEquals(TrackerIds.MANGABAKA, error.syncId)
    }

    @Test
    fun `refresh of a series MangaBaka no longer has is NotFound`() {
        server.enqueue(json("library_377.json"))
        server.enqueue(status(404))

        assertThrows<TrackerException.NotFound> { runTest { service(server).refresh(onePiece) } }
    }

    @Test
    fun `any other error of the library lookup is passed on`() {
        server.enqueue(status(503))

        val error = assertThrows<TrackerException.Http> { runTest { service(server).bind(onePiece) } }

        assertEquals(503, error.code)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `remove deletes the library entry`() =
        runTest {
            server.enqueue(status(200))
            val service = service(server)

            assertTrue(service.canRemoveFromService)
            assertTrue(service.removeFromService(onePiece))
            val request = server.takeRequest()

            assertEquals("DELETE", request.method)
            assertEquals("/v1/my/library/377", request.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", request.headers["Authorization"])
        }

    @Test
    fun `remove reports false when MangaBaka refuses`() =
        runTest {
            server.enqueue(status(404))

            assertFalse(service(server).removeFromService(onePiece))
        }

    @Test
    fun `a 401 is Unauthorized`() {
        server.enqueue(status(401))

        val error = assertThrows<TrackerException.Unauthorized> { runTest { service(server).refresh(onePiece) } }

        assertEquals(TrackerIds.MANGABAKA, error.syncId)
    }

    @Test
    fun `a server that never answers times out`() {
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

        assertThrows<InterruptedIOException> { runTest { service(server).search("one piece") } }
    }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val update =
                async(start = CoroutineStart.UNDISPATCHED) {
                    service(server).update(onePiece.copy(status = MangaBaka.READING))
                }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            update.cancel()
            update.join()

            assertTrue(update.isCancelled)
            assertThrows<CancellationException> { runBlocking { update.await() } }
        }

    @Test
    fun `cancelling a removal is not reported as a refusal`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val remove = async(start = CoroutineStart.UNDISPATCHED) { service(server).removeFromService(onePiece) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            remove.cancel()
            remove.join()

            assertThrows<CancellationException> { runBlocking { remove.await() } }
        }

    @Test
    fun `malformed JSON is InvalidResponse`() {
        server.enqueue(MockResponse.Builder().body("""{"data": [{"id": """).build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).search("one piece") } }
    }

    @Test
    fun `a library entry with a status J2K doesn't know is InvalidResponse`() {
        server.enqueue(json("library_unknown_state.json"))
        server.enqueue(json("series_377.json"))

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).refresh(onePiece) } }
    }

    @Test
    fun `a status MangaBaka doesn't have is refused before any request`() {
        assertThrows<IllegalArgumentException> { runTest { service(server).update(onePiece.copy(status = 42)) } }

        assertEquals(0, server.requestCount)
    }

    private fun RecordedRequest.bodyText(): String = checkNotNull(body).utf8()
}
