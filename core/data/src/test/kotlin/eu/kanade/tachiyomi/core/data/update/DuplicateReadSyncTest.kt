package eu.kanade.tachiyomi.core.data.update

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.ChapterSyncResult
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** J2K's "Mark duplicate read chapter as read" after fetching: a number already read arrives read and is no news. */
class DuplicateReadSyncTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")

    @Test
    fun `a new chapter with a read number arrives read and is not reported as new`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            withDatabase { database ->
                val workId = seed(database, dispatcher)
                val result = sync(database, dispatcher, isMarked = true)

                assertEquals(ChapterSyncResult(added = listOf("/b3", "/b2", "/side"), updated = 0), result)
                assertEquals(setOf("/a1", "/extra", "/b1"), readPaths(database, workId))
            }
        }

    @Test
    fun `with the setting off a duplicate stays unread and is reported`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            withDatabase { database ->
                val workId = seed(database, dispatcher)
                val result = sync(database, dispatcher, isMarked = false)

                assertEquals(listOf("/b3", "/b2", "/b1", "/side"), result?.added)
                assertEquals(setOf("/a1", "/extra"), readPaths(database, workId))
            }
        }

    // Chapter 1 is read and chapter 2 is not; the read chapter without a number says nothing about other ones.
    private suspend fun seed(
        database: TachiDatabase,
        dispatcher: CoroutineDispatcher,
    ): Long {
        val workId = database.libraryQueries.insertWorkRow(WorkSeed())
        val library = LibraryRepository(database, dispatcher)

        SourceChapterSync(database, dispatcher).syncChapters(
            key = key,
            chapters = STORED,
            fetchedAt = 1L,
        )
        library.setChapterRead(key = key, chapterPath = "/a1", read = true)
        library.setChapterRead(key = key, chapterPath = "/extra", read = true)

        return workId
    }

    private suspend fun sync(
        database: TachiDatabase,
        dispatcher: CoroutineDispatcher,
        isMarked: Boolean,
    ): ChapterSyncResult? =
        SourceChapterSync(database, dispatcher) { isMarked }.syncChapters(
            key = key,
            chapters =
                STORED +
                    listOf(
                        SourceChapter(path = "/b3", title = "/b3", chapterNumber = 3.0),
                        SourceChapter(path = "/b2", title = "/b2", chapterNumber = 2.0),
                        SourceChapter(path = "/b1", title = "/b1", chapterNumber = 1.0),
                        SourceChapter(path = "/side", title = "/side", chapterNumber = -1.0),
                    ),
            fetchedAt = 1_000L,
        )

    private fun readPaths(
        database: TachiDatabase,
        workId: Long,
    ): Set<String> =
        database.libraryQueries
            .chapters(workId)
            .executeAsList()
            .filter { it.read }
            .map { it.path }
            .toSet()

    private suspend fun withDatabase(block: suspend (TachiDatabase) -> Unit) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            block(TachiDatabase(driver))
        }
    }

    private companion object {
        val STORED =
            listOf(
                SourceChapter(path = "/a2", title = "/a2", chapterNumber = 2.0),
                SourceChapter(path = "/a1", title = "/a1", chapterNumber = 1.0),
                SourceChapter(path = "/extra", title = "/extra", chapterNumber = -1.0),
            )
    }
}
