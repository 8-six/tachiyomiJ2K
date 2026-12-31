package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SharedCategoryEditingTest {
    private val manga = WorkKey(sourceId = 7L, path = "/manga")
    private val novel = WorkKey(sourceId = 8L, path = "/novel")

    @Test
    fun `a new category has a row for each kind, and its name is taken for both`() =
        withLibrary { database, editing ->
            assertTrue(editing.shared.create("Reading"))
            assertEquals(listOf("MANGA Reading", "NOVEL Reading"), rows(database))

            assertFalse(editing.shared.create("reading"))
        }

    @Test
    fun `an edit reaches the rows of both kinds`() =
        withLibrary { database, editing ->
            editing.shared.create("Reading")
            editing.shared.create("Later")

            assertFalse(editing.shared.rename(name = "Reading", newName = "later"))
            assertTrue(editing.shared.rename(name = "Reading", newName = "Now"))
            assertTrue(editing.shared.reorder(listOf("Later", "Now")))
            assertFalse(editing.shared.reorder(listOf("Later")))
            editing.shared.setSort(name = "Now", mangaSort = 'b')

            val stored = database.libraryQueries.categories().executeAsList()

            assertEquals(
                setOf("Later" to 0L, "Now" to 1L),
                stored.map { row -> row.name to row.sort_order }.toSet(),
            )
            assertEquals(
                listOf("b", "b"),
                stored.filter { row -> row.name == "Now" }.map { row -> row.manga_sort },
            )
        }

    @Test
    fun `removing a category takes both rows, and undo puts them back with their works`() =
        withLibrary { database, editing ->
            editing.shared.create("Reading")
            editing.shared.assign(keys = listOf(manga, novel), added = setOf("Reading"), removed = emptySet())

            val removed = editing.shared.remove("Reading")

            assertEquals(emptyList<String>(), rows(database))

            assertTrue(editing.shared.restore(removed))
            assertEquals(listOf("Reading"), categoryNames(database, manga))
            assertEquals(listOf("Reading"), categoryNames(database, novel))
        }

    @Test
    fun `a novel can enter a category only manga had, which takes the place of the other`() =
        withLibrary { database, editing ->
            editing.createCategory(name = "Later", kind = MediaKind.MANGA)
            editing.createCategory(name = "Reading", kind = MediaKind.MANGA)

            assertTrue(editing.shared.moveWork(key = novel, from = null, to = "Reading"))

            val places =
                database.libraryQueries
                    .categories()
                    .executeAsList()
                    .filter { row -> row.name == "Reading" }
                    .map { row -> row.sort_order }

            assertEquals(2, places.size)
            assertEquals(1, places.distinct().size)
            assertEquals(listOf("Reading"), categoryNames(database, novel))
        }

    @Test
    fun `the manual order counts manga and novels together`() =
        withLibrary { database, editing ->
            editing.shared.create("Reading")
            editing.shared.assign(keys = listOf(manga, novel), added = setOf("Reading"), removed = emptySet())

            assertTrue(editing.shared.rearrange(name = "Reading", orderedKeys = listOf(novel, manga)))
            assertEquals(listOf(0L, 1L), listOf(novel, manga).map { key -> position(database, key) })
        }

    private fun rows(database: TachiDatabase): List<String> =
        database.libraryQueries
            .categories()
            .executeAsList()
            .map { row -> "${row.kind} ${row.name}" }
            .sorted()

    private fun categoryNames(
        database: TachiDatabase,
        key: WorkKey,
    ): List<String> =
        database.libraryQueries
            .categoriesByWork(workId(database, key))
            .executeAsList()
            .map { row -> row.name }

    private fun position(
        database: TachiDatabase,
        key: WorkKey,
    ): Long? =
        database.libraryQueries
            .categoriesByWork(workId(database, key))
            .executeAsOne()
            .position

    private fun workId(
        database: TachiDatabase,
        key: WorkKey,
    ): Long =
        database.libraryQueries
            .workByKey(source_id = key.sourceId, path = key.path)
            .executeAsOne()
            .id

    private fun withLibrary(block: suspend TestScope.(TachiDatabase, LibraryEditingRepository) -> Unit) =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/manga", kind = MediaKind.MANGA))
                database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 8L, path = "/novel", kind = MediaKind.NOVEL))

                block(database, LibraryEditingRepository(database, StandardTestDispatcher(testScheduler)))
            }
        }
}
