@file:Suppress("MissingUseCall") // MockWebServer owns the dispatcher and the response buffers.

package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.epochMillis
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.ioFailure
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.json
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.query
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.status
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.variables
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AnilistLibraryTest {
    private val server = MockWebServer()
    private val store = FakeTrackStore()

    private val onePiece =
        Track(
            syncId = TrackerIds.ANILIST,
            workId = 7,
            mediaId = 30_013,
            title = "One Piece",
            totalChapters = 1100,
            trackingUrl = "https://anilist.co/manga/30013",
        )

    @BeforeEach
    fun setUp() {
        server.start()
        AnilistTestSupport.logIn(store)
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `search reads the results and leaves novels out`() =
        runTest {
            server.enqueue(json("search.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val results = anilist.search("one piece")

            val recorded = server.takeRequest()
            val first = results.first()
            val second = results.last()

            assertEquals("POST", recorded.method)
            assertEquals("Bearer $FAKE_TOKEN", recorded.headers["Authorization"])
            assertEquals(AnilistQueries.searchQuery(novel = false), query(recorded))
            assertTrue(query(recorded).contains("format_not_in: [NOVEL]"))
            assertEquals(JsonPrimitive("one piece"), variables(recorded)["query"])
            assertEquals(2, results.size)
            assertEquals(30_013L, first.track.mediaId)
            assertEquals(TrackerIds.ANILIST, first.track.syncId)
            assertEquals("One Piece", first.track.title)
            assertEquals(0, first.track.totalChapters)
            assertEquals("https://anilist.co/manga/30013", first.track.trackingUrl)
            assertTrue(first.coverUrl.endsWith("bx30013-tZVlfBCHbrNL.jpg"))
            assertTrue(first.summary.startsWith("Gol D. Roger"))
            assertEquals("RELEASING", first.publishingStatus)
            assertEquals("MANGA", first.publishingType)
            assertEquals("1997-07-22", first.startDate)
            assertEquals(42, second.track.totalChapters)
            assertEquals("ONE-SHOT", second.publishingType)
            assertEquals("", second.summary)
            assertEquals("", second.startDate)
        }

    @Test
    fun `novel search asks for the novel format only`() =
        runTest {
            server.enqueue(json("search_novel.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val results = anilist.search(query = "mushoku tensei", novel = true)

            val recorded = server.takeRequest()

            assertTrue(anilist.supportsNovels)
            assertEquals(AnilistQueries.searchQuery(novel = true), query(recorded))
            assertTrue(query(recorded).contains("format_in: [NOVEL]"))
            assertFalse(query(recorded).contains("format_not_in"))
            assertEquals("NOVEL", results.single().publishingType)
            assertEquals(286, results.single().track.totalChapters)
        }

    @Test
    fun `binding an entry already in the list takes its progress and saves it`() =
        runTest {
            server.enqueue(json("library_entry.json"))
            server.enqueue(json("save_entry_update.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val bound = anilist.bind(onePiece)

            val find = server.takeRequest()
            val save = server.takeRequest()

            assertEquals(AnilistQueries.findLibraryMangaQuery(), query(find))
            assertEquals(
                buildJsonObject {
                    put(key = "id", value = 4242)
                    put(key = "manga_id", value = 30_013)
                },
                variables(find),
            )
            assertEquals(AnilistQueries.updateInLibraryQuery(), query(save))
            assertEquals(JsonPrimitive(987_654), variables(save)["listId"])
            assertEquals(JsonPrimitive("REPEATING"), variables(save)["status"])
            assertEquals(JsonPrimitive(85), variables(save)["score"])
            assertEquals(JsonPrimitive(1093), variables(save)["progress"])
            assertEquals(JsonPrimitive(true), variables(save)["private"])
            assertEquals(987_654L, bound.libraryId)
            assertEquals(7L, bound.workId)
            assertEquals(Anilist.REREADING, bound.status)
            assertEquals(85f, bound.score)
            assertEquals(epochMillis(year = 2024, month = 3, day = 5), bound.startedReadingDate)
            assertEquals(epochMillis(year = 2026, month = 12, day = 15), bound.finishedReadingDate)
        }

    @Test
    fun `binding a new entry adds it with J2K's defaults`() =
        runTest {
            server.enqueue(json("library_empty.json"))
            server.enqueue(json("save_entry_add.json"))
            val anilist = AnilistTestSupport.service(server, store)
            val started =
                anilist.withNewTrackInfo(
                    track = onePiece.copy(score = 50f),
                    info =
                        NewTrackInfo(
                            isAllRead = false,
                            lastChapterRead = 12f,
                            firstReadAt = epochMillis(year = 2026, month = 1, day = 2),
                            lastReadAt = 0,
                        ),
                )

            val bound = anilist.bind(started)

            server.takeRequest()
            val add = server.takeRequest()

            assertEquals(AnilistQueries.addToLibraryQuery(), query(add))
            assertEquals(
                buildJsonObject {
                    put(key = "mangaId", value = 30_013)
                    put(key = "progress", value = 12)
                    put(key = "status", value = "CURRENT")
                    put(key = "private", value = false)
                    put(key = "startedAt", element = date(year = 2026, month = 1, day = 2))
                },
                variables(add),
            )
            assertEquals(555_001L, bound.libraryId)
            assertEquals(Anilist.READING, bound.status)
            assertEquals(0f, bound.score)
        }

    @Test
    fun `adding keeps the status the library gave the new track`() =
        runTest {
            server.enqueue(json("save_entry_add.json"))
            val anilist = AnilistTestSupport.service(server, store)
            val started =
                anilist.withNewTrackInfo(
                    track = onePiece,
                    info = NewTrackInfo(isAllRead = false, lastChapterRead = 0f, firstReadAt = 0, lastReadAt = 0),
                )

            val added = anilist.add(started)

            assertEquals(JsonPrimitive("PLANNING"), variables(server.takeRequest())["status"])
            assertEquals(Anilist.PLAN_TO_READ, added.status)
        }

    @Test
    fun `update sends status, score, progress and dates`() =
        runTest {
            server.enqueue(json("save_entry_update.json"))
            val anilist = AnilistTestSupport.service(server, store)
            val track =
                onePiece.copy(
                    libraryId = 987_654,
                    status = Anilist.READING,
                    score = 90f,
                    lastChapterRead = 1100f,
                    startedReadingDate = epochMillis(year = 2024, month = 3, day = 5),
                    finishedReadingDate = -1,
                    isPrivate = true,
                )

            val updated = anilist.update(track, setToRead = true)

            val save = server.takeRequest()

            assertEquals(
                buildJsonObject {
                    put(key = "listId", value = 987_654)
                    put(key = "progress", value = 1100)
                    put(key = "status", value = "COMPLETED")
                    put(key = "score", value = 90)
                    put(key = "private", value = true)
                    put(key = "startedAt", element = date(year = 2024, month = 3, day = 5))
                    put(key = "completedAt", element = JsonObject(emptyMap()))
                },
                variables(save),
            )
            assertEquals(Anilist.COMPLETED, updated.status)
            assertEquals(epochMillis(year = 2026, month = 12, day = 15), updated.finishedReadingDate)
            assertEquals(1, server.requestCount)
        }

    @Test
    fun `update looks the list entry up when the track has none`() =
        runTest {
            server.enqueue(json("library_entry.json"))
            server.enqueue(json("save_entry_update.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val updated = anilist.update(onePiece.copy(status = Anilist.READING, lastChapterRead = 3f))

            server.takeRequest()

            assertEquals(JsonPrimitive(987_654), variables(server.takeRequest())["listId"])
            assertEquals(987_654L, updated.libraryId)
        }

    @Test
    fun `update of a work missing from the list is not found`() =
        runTest {
            server.enqueue(json("library_empty.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val error = ioFailure { anilist.update(onePiece) }

            assertInstanceOf(TrackerException.NotFound::class.java, error)
        }

    @Test
    fun `finishing a reread counts one more reread`() =
        runTest {
            server.enqueue(json("save_entry_update.json"))
            server.enqueue(json("repeat.json"))
            server.enqueue(json("repeat_saved.json"))
            val anilist = AnilistTestSupport.service(server, store)
            val track = onePiece.copy(libraryId = 987_654, status = Anilist.REREADING, lastChapterRead = 1100f)

            val updated = anilist.update(track)

            server.takeRequest()
            val read = server.takeRequest()
            val save = server.takeRequest()

            assertEquals(Anilist.COMPLETED, updated.status)
            assertEquals(JsonPrimitive(987_654), variables(read)["id"])
            assertTrue(query(read).contains("MediaList(id: \$id) { repeat }"))
            assertEquals(
                buildJsonObject {
                    put(key = "id", value = 987_654)
                    put(key = "repeat", value = 3)
                },
                variables(save),
            )
        }

    @Test
    fun `a reread that can't be counted still saves the entry`() =
        runTest {
            server.enqueue(json("save_entry_update.json"))
            server.enqueue(status(code = 500))
            val anilist = AnilistTestSupport.service(server, store)
            val track = onePiece.copy(libraryId = 987_654, status = Anilist.REREADING, lastChapterRead = 1100f)

            val updated = anilist.update(track)

            assertEquals(Anilist.COMPLETED, updated.status)
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `refresh takes the list entry's progress, title and chapter count`() =
        runTest {
            server.enqueue(json("library_entry.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val refreshed = anilist.refresh(onePiece.copy(title = "Old title", totalChapters = 0, libraryId = 1))

            assertEquals("One Piece", refreshed.title)
            assertEquals(1100, refreshed.totalChapters)
            assertEquals(1093f, refreshed.lastChapterRead)
            assertEquals(Anilist.REREADING, refreshed.status)
            assertEquals(85f, refreshed.score)
            assertTrue(refreshed.isPrivate)
            assertEquals(0L, refreshed.finishedReadingDate)
            assertEquals(1L, refreshed.libraryId)
        }

    @Test
    fun `refresh of a work missing from the list is not found`() =
        runTest {
            server.enqueue(json("library_empty.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val error = ioFailure { anilist.refresh(onePiece) }

            assertInstanceOf(TrackerException.NotFound::class.java, error)
        }

    @Test
    fun `remove deletes the list entry`() =
        runTest {
            server.enqueue(json("delete.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val isRemoved = anilist.removeFromService(onePiece.copy(libraryId = 987_654))

            val recorded = server.takeRequest()

            assertTrue(anilist.canRemoveFromService)
            assertTrue(isRemoved)
            assertEquals(AnilistQueries.deleteFromLibraryQuery(), query(recorded))
            assertEquals(JsonPrimitive(987_654), variables(recorded)["listId"])
        }

    @Test
    fun `a rejected request is unauthorized`() =
        runTest {
            server.enqueue(status(code = 401))
            val anilist = AnilistTestSupport.service(server, store)

            val error = ioFailure { anilist.search("one piece") }

            assertInstanceOf(TrackerException.Unauthorized::class.java, error)
            assertFalse(error.message.orEmpty().contains(FAKE_TOKEN))
        }

    @Test
    fun `malformed JSON is an invalid response`() =
        runTest {
            server.enqueue(json("malformed.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val error = ioFailure { anilist.search("one piece") }

            assertInstanceOf(TrackerException.InvalidResponse::class.java, error)
        }

    @Test
    fun `a GraphQL error without data is an invalid response`() =
        runTest {
            server.enqueue(json("errors.json"))
            val anilist = AnilistTestSupport.service(server, store)

            val error = ioFailure { anilist.refresh(onePiece) }

            assertInstanceOf(TrackerException.InvalidResponse::class.java, error)
        }

    @Test
    fun `a call without a stored user id is unauthorized`() =
        runTest {
            val anilist = AnilistTestSupport.service(server, FakeTrackStore())

            val error = ioFailure { anilist.bind(onePiece) }

            assertInstanceOf(TrackerException.Unauthorized::class.java, error)
            assertEquals(0, server.requestCount)
        }

    private fun date(
        year: Int,
        month: Int,
        day: Int,
    ): JsonObject =
        buildJsonObject {
            put(key = "year", value = year)
            put(key = "month", value = month)
            put(key = "day", value = day)
        }
}
