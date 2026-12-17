package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import eu.kanade.tachiyomi.domain.library.SmartMergeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WorkChapterSettingsTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")
    private val missing = WorkKey(sourceId = 1L, path = "/missing")

    @Test
    fun `chapter flags and scanlator choices are stored on the work`() =
        runTest {
            withDatabase(this) { database, library ->
                val editing = LibraryEditingRepository(database, StandardTestDispatcher(testScheduler))
                val settings =
                    ScanlatorSettings(
                        hidden = setOf("Beta", "Alpha"),
                        priority = listOf("Gamma", "Alpha"),
                        mergeMode = SmartMergeMode.DISABLED,
                    )

                assertTrue(editing.chapterSettings.setChapterFlags(key = key, flags = 0x1101))
                assertTrue(editing.chapterSettings.setScanlators(key = key, settings = settings))

                val metadata = checkNotNull(library.getWorkMetadata(key))

                assertEquals(0x1101, metadata.chapterFlags)
                assertEquals("Alpha & Beta", metadata.filteredScanlators)
                assertEquals("Gamma & Alpha", metadata.scanlatorPriority)
                assertEquals(2, metadata.smartMergeMode)

                assertTrue(editing.chapterSettings.setScanlators(key = key, settings = ScanlatorSettings()))

                val cleared = checkNotNull(library.getWorkMetadata(key))

                assertNull(cleared.filteredScanlators)
                assertNull(cleared.scanlatorPriority)
                assertEquals(0, cleared.smartMergeMode)
                assertFalse(editing.chapterSettings.setChapterFlags(key = missing, flags = 1))
                assertFalse(editing.chapterSettings.setScanlators(key = missing, settings = settings))
            }
        }

    @Test
    fun `marking chapters unread restarts them and counts only changed ones`() =
        runTest {
            withDatabase(this) { database, library ->
                val chapters = ChapterRepository(database, StandardTestDispatcher(testScheduler))

                assertEquals(2, chapters.setChaptersRead(key = key, paths = listOf("/1", "/2", "/2"), isRead = true))
                assertEquals(0, chapters.setChaptersRead(key = key, paths = listOf("/1"), isRead = true))
                assertEquals(1, chapters.setChaptersRead(key = key, paths = listOf("/3", "/gone"), isRead = false))
                assertEquals(0, chapters.setChaptersRead(key = missing, paths = listOf("/1"), isRead = true))

                val stored = checkNotNull(library.getWork(key)).chapters.associateBy { chapter -> chapter.path }

                assertTrue(checkNotNull(stored["/2"]).isRead)
                assertEquals(5L, checkNotNull(stored["/2"]).position.index)
                assertFalse(checkNotNull(stored["/3"]).isRead)
                assertEquals(0L, checkNotNull(stored["/3"]).position.index)
            }
        }

    private suspend fun withDatabase(
        scope: TestScope,
        block: suspend (TachiDatabase, LibraryRepository) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val workId = database.libraryQueries.insertWorkRow(WorkSeed(path = key.path))

            database.libraryQueries.insertChapterRow(workId, ChapterSeed(path = "/1"))
            database.libraryQueries.insertChapterRow(workId, ChapterSeed(path = "/2", position = 5L))
            database.libraryQueries.insertChapterRow(workId, ChapterSeed(path = "/3", position = 7L, isRead = true))

            block(database, LibraryRepository(database, StandardTestDispatcher(scope.testScheduler)))
        }
    }
}
