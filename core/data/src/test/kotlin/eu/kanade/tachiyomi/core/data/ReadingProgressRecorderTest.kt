package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingProgressRecorderTest {
    private val key = WorkKey(sourceId = 7L, path = "/work")
    private val start = ProgressSnapshot(chapterPath = "/c1", position = ReadingPosition.Page(0), isRead = false)

    @Test
    fun `small moves wait for the debounce and the last page marks the chapter read`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                var now = 0L
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val recorder =
                    ReadingProgressRecorder(library = library, key = key, kind = MediaKind.MANGA, clock = { now })

                database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.MANGA))
                database.libraryQueries.insertChapter(
                    work_id =
                        database.libraryQueries
                            .workByKey(7L, "/work")
                            .executeAsOne()
                            .id,
                    path = "/c1",
                    title = "Chapter 1",
                    source_order = 0,
                    position = 0,
                    read = false,
                    bookmarked = false,
                )

                val skipped =
                    recorder.record(
                        saved = start,
                        candidate = start.copy(position = ReadingPosition.Page(1)),
                        isAtChapterEnd = false,
                    )

                now = 2_000L
                val saved =
                    recorder.record(
                        saved = skipped,
                        candidate = start.copy(position = ReadingPosition.Page(1)),
                        isAtChapterEnd = false,
                    )
                val finished =
                    recorder.record(
                        saved = saved,
                        candidate = start.copy(position = ReadingPosition.Page(2)),
                        isAtChapterEnd = true,
                    )
                val stored = checkNotNull(library.getWork(key)).chapters.single()

                assertEquals(start, skipped)
                assertEquals(ReadingPosition.Page(1), saved.position)
                assertEquals(ProgressSnapshot("/c1", ReadingPosition.Page(2), isRead = true), finished)
                assertEquals(ReadingPosition.Page(2), stored.position)
                assertEquals(true, stored.isRead)
            }
        }

    @Test
    fun `a delayed session cannot overwrite later progress or mark a read chapter unread`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val first = ReadingProgressRecorder(library, key, MediaKind.MANGA)
                val delayed = ReadingProgressRecorder(library, key, MediaKind.MANGA)
                val workId =
                    database.libraryQueries.insertWorkRow(
                        WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.MANGA),
                    )

                database.libraryQueries.insertChapter(
                    work_id = workId,
                    path = "/c1",
                    title = "Chapter 1",
                    source_order = 0,
                    position = 0,
                    read = false,
                    bookmarked = false,
                )

                val completed =
                    first.record(
                        saved = start,
                        candidate = start.copy(position = ReadingPosition.Page(9)),
                        isAtChapterEnd = true,
                    )
                val stale =
                    delayed
                        .record(
                            saved = start,
                            candidate = start.copy(position = ReadingPosition.Page(3)),
                            isAtChapterEnd = false,
                            isForced = true,
                        )
                val stored = checkNotNull(library.getWork(key)).chapters.single()

                assertEquals(completed, stale)
                assertEquals(ReadingPosition.Page(9), stored.position)
                assertEquals(true, stored.isRead)
            }
        }

    @Test
    fun `a chapter marked unread resets the session and allows new progress`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val recorder = ReadingProgressRecorder(library, key, MediaKind.MANGA)
                val workId =
                    database.libraryQueries.insertWorkRow(
                        WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.MANGA),
                    )

                database.libraryQueries.insertChapter(
                    work_id = workId,
                    path = "/c1",
                    title = "Chapter 1",
                    source_order = 0,
                    position = 4,
                    read = true,
                    bookmarked = false,
                )

                val stale = ProgressSnapshot("/c1", ReadingPosition.Page(4), isRead = true)

                library.setChapterRead(key = key, chapterPath = "/c1", read = false)

                val afterReset =
                    recorder.record(
                        saved = stale,
                        candidate = ProgressSnapshot("/c1", ReadingPosition.Page(6), isRead = false),
                        isAtChapterEnd = false,
                        isForced = true,
                    )
                val resetChapter = checkNotNull(library.getWork(key)).chapters.single()

                assertEquals(ProgressSnapshot("/c1", ReadingPosition.Page(0), isRead = false), afterReset)
                assertEquals(ReadingPosition.Page(0), resetChapter.position)
                assertEquals(false, resetChapter.isRead)

                val progressed =
                    recorder.record(
                        saved = afterReset,
                        candidate = ProgressSnapshot("/c1", ReadingPosition.Page(2), isRead = false),
                        isAtChapterEnd = false,
                        isForced = true,
                    )
                val finished =
                    recorder.record(
                        saved = progressed,
                        candidate = ProgressSnapshot("/c1", ReadingPosition.Page(3), isRead = false),
                        isAtChapterEnd = true,
                    )
                val stored = checkNotNull(library.getWork(key)).chapters.single()

                assertEquals(ProgressSnapshot("/c1", ReadingPosition.Page(2), isRead = false), progressed)
                assertEquals(ProgressSnapshot("/c1", ReadingPosition.Page(3), isRead = true), finished)
                assertEquals(ReadingPosition.Page(3), stored.position)
                assertEquals(true, stored.isRead)
            }
        }

    @Test
    fun `stale progress cannot restore the position of a chapter marked unread`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId =
                    database.libraryQueries.insertWorkRow(
                        WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.MANGA),
                    )

                database.libraryQueries.insertChapter(
                    work_id = workId,
                    path = "/c1",
                    title = "Chapter 1",
                    source_order = 0,
                    position = 4,
                    read = false,
                    bookmarked = false,
                )

                val previous = ProgressSnapshot("/c1", ReadingPosition.Page(4), isRead = false)

                library.setChapterRead(key = key, chapterPath = "/c1", read = false)
                val returned =
                    library.saveReaderProgress(
                        key = key,
                        progress = ProgressSnapshot("/c1", ReadingPosition.Page(4), isRead = false),
                        previous = previous,
                    )
                val stored = checkNotNull(library.getWork(key)).chapters.single()

                assertEquals(ProgressSnapshot("/c1", ReadingPosition.Page(0), isRead = false), returned)
                assertEquals(ReadingPosition.Page(0), stored.position)
                assertEquals(false, stored.isRead)
            }
        }

    @Test
    fun `a chapter that ends read goes to the trackers, read again too, and a move inside it does not`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val tracking = FakeTrackProgressSync()
                val recorder =
                    ReadingProgressRecorder(
                        library = library,
                        key = key,
                        kind = MediaKind.MANGA,
                        tracking = tracking,
                    )

                database.libraryQueries.insertChapter(
                    work_id =
                        database.libraryQueries.insertWorkRow(
                            WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.MANGA),
                        ),
                    path = "/c1",
                    title = "Chapter 1",
                    source_order = 0,
                    position = 0,
                    read = false,
                    bookmarked = false,
                )

                val moved =
                    recorder.record(
                        saved = start,
                        candidate = start.copy(position = ReadingPosition.Page(3)),
                        isAtChapterEnd = false,
                        isForced = true,
                    )
                val finished =
                    recorder.record(
                        saved = moved,
                        candidate = start.copy(position = ReadingPosition.Page(5)),
                        isAtChapterEnd = true,
                    )

                recorder.record(saved = finished, candidate = finished.copy(isRead = false), isAtChapterEnd = true)

                assertEquals(listOf("/c1", "/c1"), tracking.read)
                assertEquals(1, tracking.keptQuestions)
            }
        }

    @Test
    fun `a session that keeps no progress writes nothing and sends nothing`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val tracking = FakeTrackProgressSync(isKept = false)
                val recorder =
                    ReadingProgressRecorder(
                        library = library,
                        key = key,
                        kind = MediaKind.MANGA,
                        tracking = tracking,
                    )

                database.libraryQueries.insertChapter(
                    work_id =
                        database.libraryQueries.insertWorkRow(
                            WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.MANGA),
                        ),
                    path = "/c1",
                    title = "Chapter 1",
                    source_order = 0,
                    position = 0,
                    read = false,
                    bookmarked = false,
                )

                val returned =
                    recorder.record(
                        saved = start,
                        candidate = start.copy(position = ReadingPosition.Page(5)),
                        isAtChapterEnd = true,
                    )
                val stored = checkNotNull(library.getWork(key)).chapters.single()

                assertEquals(start, returned)
                assertEquals(ReadingPosition.Page(0), stored.position)
                assertEquals(false, stored.isRead)
                assertTrue(tracking.read.isEmpty())
            }
        }

    @Test
    fun `a novel save stores the percent left with a forward offset and keeps it on a backward one`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val seed = WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.NOVEL)
                val workId = database.libraryQueries.insertWorkRow(seed)
                val opened = ProgressSnapshot(chapterPath = "/c1", position = ReadingPosition.Text(0), isRead = false)

                database.libraryQueries.insertChapter(
                    work_id = workId,
                    path = "/c1",
                    title = "Chapter 1",
                    source_order = 0,
                    position = 0,
                    read = false,
                    bookmarked = false,
                )

                val forward = opened.copy(position = ReadingPosition.Text(600), pagesLeft = 40)
                val saved = checkNotNull(library.saveReaderProgress(key = key, progress = forward, previous = opened))

                library.saveReaderProgress(
                    key = key,
                    progress = opened.copy(position = ReadingPosition.Text(100), pagesLeft = 90),
                    previous = saved,
                )

                val stored = database.libraryQueries.chapterByKey(workId, "/c1").executeAsOne()

                assertEquals(600L, stored.position)
                assertEquals(40L, stored.pages_left)
            }
        }
}
