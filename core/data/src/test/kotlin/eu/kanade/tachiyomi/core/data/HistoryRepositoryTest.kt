package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryRepositoryTest {
    @Test
    fun `recent history joins work and chapter and sorts by last read descending`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val mangaKey = WorkKey(sourceId = 1L, path = "/manga")
            val novelKey = WorkKey(sourceId = 2L, path = "/novel")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val mangaId = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/manga", title = "Manga"))
                val novelId =
                    queries.insertWorkRow(
                        WorkSeed(sourceId = 2L, path = "/novel", title = "Novel", kind = MediaKind.NOVEL),
                    )

                queries.insertChapterRow(mangaId, ChapterSeed(path = "/m1", title = "Manga 1", sourceOrder = 3L))
                queries.insertChapterRow(novelId, ChapterSeed(path = "/n1", title = "Novel 1", sourceOrder = 7L))
                val repository = HistoryRepository(database, dispatcher)

                assertTrue(repository.saveHistory(mangaKey, HistoryRecord("/m1", lastRead = 100L, readDuration = 20L)))
                assertTrue(repository.saveHistory(novelKey, HistoryRecord("/n1", lastRead = 300L, readDuration = 40L)))
                val updated = HistoryRecord("/m1", lastRead = 200L, readDuration = 25L)
                val isUpdated = repository.saveHistory(mangaKey, updated)
                val recent = repository.getRecentHistory()
                val limited = repository.getRecentHistory(limit = 1)
                val stored = repository.getHistoryEntry(mangaKey, "/m1")

                assertTrue(isUpdated)
                assertEquals(listOf("/n1", "/m1"), recent.map { it.chapterPath })
                assertEquals(novelKey, recent.first().workKey)
                assertEquals(MediaKind.NOVEL, recent.first().kind)
                assertEquals("Novel", recent.first().workTitle)
                assertEquals("Novel 1", recent.first().chapterTitle)
                assertEquals(7L, recent.first().sourceOrder)
                assertEquals(300L, recent.first().lastRead)
                assertEquals(40L, recent.first().readDuration)
                assertEquals("/n1", limited.single().chapterPath)
                assertEquals(updated, stored)
                assertEquals(listOf(updated), repository.getHistory(mangaKey))
                assertTrue(repository.getRecentHistory(limit = 0).isEmpty())
                assertInvalidLimit { repository.getRecentHistory(limit = -1) }
            }
        }

    @Test
    fun `a reading adds its time and never moves the last read back`() =
        runTest {
            val key = WorkKey(sourceId = 1L, path = "/work")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val workId = database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/work"))

                database.libraryQueries.insertChapterRow(workId, ChapterSeed(path = "/ch"))
                val repository = HistoryRepository(database, StandardTestDispatcher(testScheduler))

                assertTrue(repository.addReading(key = key, chapterPath = "/ch", readAt = 100L, durationMillis = 20L))
                assertTrue(repository.addReading(key = key, chapterPath = "/ch", readAt = 90L, durationMillis = 5L))
                assertFalse(repository.addReading(key = key, chapterPath = "/gone", readAt = 1L, durationMillis = 1L))
                assertEquals(
                    listOf(HistoryRecord("/ch", lastRead = 100L, readDuration = 25L)),
                    repository.getHistory(key),
                )
            }
        }

    @Test
    fun `history rejects invalid values and supports deletion and cleanup`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val key = WorkKey(sourceId = 1L, path = "/work")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/work"))
                val repository = HistoryRepository(database, dispatcher)

                assertFalse(repository.saveHistory(key, HistoryRecord("/ch", lastRead = -1L, readDuration = 0L)))
                assertFalse(repository.saveHistory(key, HistoryRecord("/ch", lastRead = 1L, readDuration = -1L)))
                assertFalse(repository.saveHistory(key, HistoryRecord(" ", lastRead = 1L, readDuration = 0L)))
                assertTrue(repository.saveHistory(key, HistoryRecord("/zero", lastRead = 0L, readDuration = 0L)))
                assertTrue(repository.saveHistory(key, HistoryRecord("/ch", lastRead = 50L, readDuration = 10L)))
                val beforeCleanup = repository.getHistory(key).map { it.chapterPath }
                val isDeleted = repository.deleteHistory(key, "/ch")

                repository.deleteHistoryWithoutLastRead()

                assertTrue(isDeleted)
                assertFalse(repository.deleteHistory(key, "/ch"))
                assertEquals(listOf("/ch", "/zero"), beforeCleanup)
                assertTrue(repository.getHistory(key).isEmpty())
                assertNull(repository.getHistoryEntry(key, "/ch"))

                repository.clearHistory()

                assertTrue(repository.getHistory(key).isEmpty())
                assertTrue(repository.getRecentHistory().isEmpty())
            }
        }

    private suspend fun assertInvalidLimit(block: suspend () -> Unit) {
        val failure =
            try {
                block()
                null
            } catch (error: IllegalArgumentException) {
                error
            }

        assertNotNull(failure)
    }
}
