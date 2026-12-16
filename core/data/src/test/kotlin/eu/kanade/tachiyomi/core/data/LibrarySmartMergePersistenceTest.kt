package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryQuery
import eu.kanade.tachiyomi.domain.library.LibrarySmartMergeSettings
import eu.kanade.tachiyomi.domain.library.arrange
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibrarySmartMergePersistenceTest {
    @Test
    fun `smart merge reduces library chapters without deleting stored chapters`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val key = WorkKey(sourceId = 7L, path = "/work")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val workId = queries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/work", title = "Work"))

                ChapterRepository(database, dispatcher).saveChapters(
                    key = key,
                    chapters =
                        listOf(
                            ChapterRecord(
                                path = "/a-1",
                                title = "Chapter 1",
                                scanlator = "A",
                                chapterNumber = 1.0,
                                sourceOrder = 1L,
                            ),
                            ChapterRecord(
                                path = "/b-1",
                                title = "Chapter 1",
                                scanlator = "B",
                                chapterNumber = 1.0,
                                sourceOrder = 2L,
                            ),
                        ),
                )

                val library = LibraryRepository(database, dispatcher)
                val entry = library.getLibraryEntries().single()
                val query = LibraryQuery()
                val arrangedGroup =
                    query.arrange(
                        entries = listOf(entry),
                        smartMergeSettings = LibrarySmartMergeSettings(isEnabledGlobally = true),
                    )
                val arranged = arrangedGroup.single().entries.single()
                val storedChapters = library.getWork(key)?.chapters

                assertEquals(1, arranged.totalChapters)
                assertEquals(2, storedChapters?.size)
                assertEquals(2, queries.chapters(workId).executeAsList().size)
            }
        }
}
