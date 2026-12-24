package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryDownloadInfoTest {
    @Test
    fun `chapter download info returns titles and order of one chapter`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val key = WorkKey(sourceId = 5L, path = "/work")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val workId = queries.insertWorkRow(WorkSeed(sourceId = 5L, path = "/work", title = "Work"))

                queries.insertChapterRow(
                    workId = workId,
                    seed = ChapterSeed(path = "/ch1", title = "Chapter", sourceOrder = 7L),
                )
                val repository = LibraryRepository(database, dispatcher)

                assertEquals(
                    DownloadChapterInfo(
                        workTitle = "Work",
                        chapterTitle = "Chapter",
                        scanlator = null,
                        sourceOrder = 7L,
                    ),
                    repository.chapterDownloadInfo(key = key, chapterPath = "/ch1"),
                )
                assertNull(repository.chapterDownloadInfo(key = key, chapterPath = "/missing"))
                assertNull(
                    repository.chapterDownloadInfo(
                        key = WorkKey(sourceId = 6L, path = "/work"),
                        chapterPath = "/ch1",
                    ),
                )
                assertNull(
                    repository.chapterDownloadInfo(
                        key = WorkKey(sourceId = 5L, path = "/other"),
                        chapterPath = "/ch1",
                    ),
                )
            }
        }
}
