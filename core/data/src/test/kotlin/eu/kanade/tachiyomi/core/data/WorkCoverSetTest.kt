package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WorkCoverSetTest {
    private val cover = byteArrayOf(1, 2, 3)

    @Test
    fun `a page set as cover replaces only the cover and keeps the edited metadata`() =
        runTest {
            withEditing(scope = this, seed = WorkSeed()) { key, editing ->
                editing.edit(key = key, info = WorkCustomInfo(title = "Edited", genres = listOf("Drama")))

                val result = editing.setCover(key = key, bytes = cover)
                val info = editing.info(key)

                assertEquals(WorkCoverResult.SAVED, result)
                assertEquals("Edited", info?.title)
                assertEquals(listOf("Drama"), info?.genres)
                assertArrayEquals(cover, editing.cover(key))
            }
        }

    @Test
    fun `a source work outside the library keeps its cover`() =
        runTest {
            withEditing(scope = this, seed = WorkSeed(isFavorite = false)) { key, editing ->
                val result = editing.setCover(key = key, bytes = cover)

                assertEquals(WorkCoverResult.NOT_IN_LIBRARY, result)
                assertNull(editing.cover(key))
            }
        }

    @Test
    fun `a local title outside the library still takes the cover`() =
        runTest {
            withEditing(scope = this, seed = WorkSeed(sourceId = 0L, isFavorite = false)) { key, editing ->
                val result = editing.setCover(key = key, bytes = cover)

                assertEquals(WorkCoverResult.SAVED, result)
                assertArrayEquals(cover, editing.cover(key))
            }
        }

    @Test
    fun `a page over the cover limit or of a missing work writes nothing`() =
        runTest {
            withEditing(scope = this, seed = WorkSeed()) { key, editing ->
                val tooLarge = editing.setCover(key = key, bytes = ByteArray(WorkCustomCover.MAX_BYTES + 1))
                val missing = editing.setCover(key = key.copy(path = "/missing"), bytes = cover)

                assertEquals(WorkCoverResult.TOO_LARGE, tooLarge)
                assertEquals(WorkCoverResult.MISSING, missing)
                assertNull(editing.cover(key))
            }
        }

    private suspend fun withEditing(
        scope: TestScope,
        seed: WorkSeed,
        block: suspend (WorkKey, WorkCustomEditing) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)

            database.libraryQueries.insertWorkRow(seed)
            block(
                WorkKey(sourceId = seed.sourceId, path = seed.path),
                LibraryEditingRepository(database, StandardTestDispatcher(scope.testScheduler)).custom,
            )
        }
    }
}
