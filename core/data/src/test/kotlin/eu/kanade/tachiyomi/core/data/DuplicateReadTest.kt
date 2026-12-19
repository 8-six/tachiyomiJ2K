package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DuplicateReadTest {
    private val key = WorkKey(sourceId = 7L, path = "/work")

    @Test
    fun `only the unread chapters with the same number become read`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.MANGA))
                val chapters = ChapterRepository(database, StandardTestDispatcher(testScheduler))
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))

                listOf("/a" to 3.0, "/b" to 3.0, "/c" to 4.0, "/side" to -1.0, "/side2" to -1.0).forEachIndexed {
                    i,
                    (path, number),
                    ->
                    chapters.saveChapter(
                        key = key,
                        chapter =
                            ChapterRecord(
                                path = path,
                                title = path,
                                sourceOrder = i.toLong(),
                                chapterNumber = number,
                            ),
                    )
                }

                assertEquals(listOf("/b"), library.markDuplicatesRead(key = key, chapterPath = "/a"))
                assertEquals(emptyList<String>(), library.markDuplicatesRead(key = key, chapterPath = "/side"))
                assertEquals(true, chapters.getChapter(key = key, chapterPath = "/b")?.isRead)
                assertEquals(false, chapters.getChapter(key = key, chapterPath = "/c")?.isRead)
            }
        }
}
