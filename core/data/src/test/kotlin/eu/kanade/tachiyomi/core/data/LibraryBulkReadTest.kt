package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBulkReadTest {
    private val first = WorkKey(sourceId = 7L, path = "/first")
    private val second = WorkKey(sourceId = 7L, path = "/second")

    @Test
    fun `marking works read changes every chapter and undo puts the old state back`() =
        withLibrary { database, editing, library ->
            seed(database)

            val marks = editing.bulk.setWorksRead(keys = listOf(first, second, WorkKey(9L, "/missing")), read = true)

            assertEquals(listOf("/a2", "/b1"), marks.map { mark -> mark.path })
            assertEquals(listOf(true, true), readStates(library, first))
            assertEquals(listOf(true), readStates(library, second))

            editing.bulk.restoreChapterReads(marks)

            assertEquals(listOf(true, false), readStates(library, first))
            assertEquals(ReadingPosition.Page(3), checkNotNull(library.getWork(first)).chapters[1].position)
        }

    @Test
    fun `marking works unread starts the read chapters over`() =
        withLibrary { database, editing, library ->
            seed(database)

            val marks = editing.bulk.setWorksRead(keys = listOf(first), read = false)
            val chapters = checkNotNull(library.getWork(first)).chapters

            assertEquals(listOf("/a1"), marks.map { mark -> mark.path })
            assertEquals(listOf(false, false), chapters.map { chapter -> chapter.isRead })
            assertEquals(ReadingPosition.Page(0), chapters[0].position)

            editing.bulk.restoreChapterReads(marks)

            assertEquals(ReadingPosition.Page(9), checkNotNull(library.getWork(first)).chapters[0].position)
        }

    private suspend fun readStates(
        library: LibraryRepository,
        key: WorkKey,
    ): List<Boolean> = checkNotNull(library.getWork(key)).chapters.map { chapter -> chapter.isRead }

    private fun seed(database: TachiDatabase) {
        val queries = database.libraryQueries
        val firstId = queries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/first", kind = MediaKind.MANGA))
        val secondId = queries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/second", kind = MediaKind.MANGA))

        queries.insertChapter(
            work_id = firstId,
            path = "/a1",
            title = "A1",
            source_order = 0,
            position = 9,
            read = true,
            bookmarked = false,
        )
        queries.insertChapter(
            work_id = firstId,
            path = "/a2",
            title = "A2",
            source_order = 1,
            position = 3,
            read = false,
            bookmarked = false,
        )
        queries.insertChapter(
            work_id = secondId,
            path = "/b1",
            title = "B1",
            source_order = 0,
            position = 0,
            read = false,
            bookmarked = false,
        )
    }

    private fun withLibrary(
        block: suspend TestScope.(TachiDatabase, LibraryEditingRepository, LibraryRepository) -> Unit,
    ) = runTest {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val dispatcher = StandardTestDispatcher(testScheduler)

            block(database, LibraryEditingRepository(database, dispatcher), LibraryRepository(database, dispatcher))
        }
    }
}
