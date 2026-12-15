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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryChapterReadTest {
    private val key = WorkKey(sourceId = 7L, path = "/work")

    @Test
    fun `marking unread resets the position and marking read keeps it`() =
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
                    read = true,
                    bookmarked = false,
                )

                assertEquals(
                    ProgressSnapshot("/c1", ReadingPosition.Page(4), isRead = true),
                    library.chapterProgress(key = key, chapterPath = "/c1"),
                )

                assertTrue(library.setChapterRead(key = key, chapterPath = "/c1", read = false))
                val unread = checkNotNull(library.getWork(key)).chapters.single()

                assertEquals(ReadingPosition.Page(0), unread.position)
                assertFalse(unread.isRead)

                assertTrue(library.setChapterRead(key = key, chapterPath = "/c1", read = true))
                val read = checkNotNull(library.getWork(key)).chapters.single()

                assertEquals(ReadingPosition.Page(0), read.position)
                assertTrue(read.isRead)
            }
        }

    @Test
    fun `read status of a missing work or chapter is not changed`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId =
                    database.libraryQueries.insertWorkRow(
                        WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.NOVEL),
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

                assertFalse(library.setChapterRead(key = key, chapterPath = "/missing", read = true))
                assertFalse(library.setChapterRead(key = WorkKey(9L, "/work"), chapterPath = "/c1", read = true))
                assertNull(library.chapterProgress(key = key, chapterPath = "/missing"))
            }
        }
}
