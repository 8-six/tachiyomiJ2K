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
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBulkCategoriesTest {
    private val first = WorkKey(sourceId = 7L, path = "/first")
    private val second = WorkKey(sourceId = 7L, path = "/second")
    private val novel = WorkKey(sourceId = 8L, path = "/novel")
    private val reading = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
    private val later = CategoryKey(kind = MediaKind.MANGA, name = "Later")
    private val novels = CategoryKey(kind = MediaKind.NOVEL, name = "Novels")

    @Test
    fun `setting categories adds and removes them per work and undo puts the old ones back`() =
        withLibrary { database, editing ->
            seed(database, editing)

            val snapshot =
                editing.bulk.setWorksCategories(
                    keys = listOf(first, second, novel, WorkKey(9L, "/missing")),
                    added = setOf(later, novels),
                    removed = setOf(reading),
                )

            assertEquals(listOf("Later"), categoryNames(database, first))
            assertEquals(listOf("Later"), categoryNames(database, second))
            assertEquals(listOf("Novels"), categoryNames(database, novel))
            assertEquals(setOf(first, second, novel), snapshot.memberships.keys)

            editing.bulk.restoreMemberships(snapshot)

            assertEquals(listOf("Reading"), categoryNames(database, first))
            assertEquals(listOf("Later", "Reading"), categoryNames(database, second))
            assertEquals(emptyList<String>(), categoryNames(database, novel))
        }

    @Test
    fun `a work that keeps its categories is left out of the undo`() =
        withLibrary { database, editing ->
            seed(database, editing)

            val snapshot =
                editing.bulk.setWorksCategories(keys = listOf(second), added = setOf(later), removed = emptySet())

            assertEquals(emptyMap<WorkKey, List<WorkMembership>>(), snapshot.memberships)
            assertEquals(listOf("Later", "Reading"), categoryNames(database, second))
        }

    @Test
    fun `removing works takes them out of the library and undo brings them back with their categories`() =
        withLibrary { database, editing ->
            seed(database, editing)
            database.libraryQueries.updateWorkFavorite(favorite = false, id = workId(database, novel))

            val snapshot = editing.bulk.removeWorks(keys = listOf(first, second, novel))

            assertEquals(setOf(first, second), snapshot.memberships.keys)
            assertEquals(listOf(false, false), listOf(first, second).map { key -> isFavorite(database, key) })
            assertEquals(emptyList<String>(), categoryNames(database, second))

            editing.bulk.restoreWorks(snapshot)

            assertEquals(
                listOf(true, true, false),
                listOf(first, second, novel).map { key -> isFavorite(database, key) },
            )
            assertEquals(listOf("Later", "Reading"), categoryNames(database, second))
        }

    private fun workId(
        database: TachiDatabase,
        key: WorkKey,
    ): Long =
        database.libraryQueries
            .workByKey(source_id = key.sourceId, path = key.path)
            .executeAsOne()
            .id

    private fun isFavorite(
        database: TachiDatabase,
        key: WorkKey,
    ): Boolean =
        database.libraryQueries
            .workByKey(source_id = key.sourceId, path = key.path)
            .executeAsOne()
            .favorite

    private fun categoryNames(
        database: TachiDatabase,
        key: WorkKey,
    ): List<String> {
        val queries = database.libraryQueries
        val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne()

        return queries
            .categoriesByWork(work.id)
            .executeAsList()
            .map { row -> row.name }
            .sorted()
    }

    private suspend fun seed(
        database: TachiDatabase,
        editing: LibraryEditingRepository,
    ) {
        val queries = database.libraryQueries

        queries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/first", kind = MediaKind.MANGA))
        queries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/second", kind = MediaKind.MANGA))
        queries.insertWorkRow(WorkSeed(sourceId = 8L, path = "/novel", kind = MediaKind.NOVEL))
        editing.createCategory(name = "Reading", kind = MediaKind.MANGA)
        editing.createCategory(name = "Later", kind = MediaKind.MANGA)
        editing.createCategory(name = "Novels", kind = MediaKind.NOVEL)
        editing.moveWork(key = first, from = null, to = reading)
        editing.moveWork(key = second, from = null, to = reading)
        editing.moveWork(key = second, from = null, to = later)
    }

    private fun withLibrary(block: suspend TestScope.(TachiDatabase, LibraryEditingRepository) -> Unit) =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                block(database, LibraryEditingRepository(database, StandardTestDispatcher(testScheduler)))
            }
        }
}
