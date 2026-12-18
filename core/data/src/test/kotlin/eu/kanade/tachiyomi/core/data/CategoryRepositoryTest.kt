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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CategoryRepositoryTest {
    @Test
    fun `category settings including update last run persist and filter by kind`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val repository = CategoryRepository(database, dispatcher)

                queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)
                queries.insertCategoryRow(name = "Novels", kind = MediaKind.NOVEL)
                val key = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
                val initial = checkNotNull(repository.getCategory(key))
                val updated =
                    initial.copy(
                        order = 4,
                        flags = 7,
                        mangaSort = 'd',
                        parentName = "Parent",
                        trackerStatus = 2,
                        updateInterval = 24,
                        updateLastRun = 500L,
                        dateAdded = 10L,
                        dateModified = 20L,
                    )

                val isSaved = repository.saveCategory(key = key, record = updated)
                val stored = repository.getCategory(key)
                val mangaCategories = repository.getCategories(MediaKind.MANGA)
                val novelCategories = repository.getCategories(MediaKind.NOVEL)
                val isLastRunSet = repository.setUpdateLastRun(key = key, timestamp = 900L)
                val isMissingSaved = repository.saveCategory(key = key, record = updated.copy(name = "Other"))
                val isMissingLastRun =
                    repository.setUpdateLastRun(
                        key = CategoryKey(kind = MediaKind.MANGA, name = "Missing"),
                        timestamp = 1000L,
                    )
                val afterLastRun = repository.getCategory(key)

                assertTrue(isSaved)
                assertEquals(updated, stored)
                assertEquals(listOf("Reading"), mangaCategories.map { it.name })
                assertEquals(listOf("Novels"), novelCategories.map { it.name })
                assertTrue(isLastRunSet)
                assertEquals(900L, afterLastRun?.updateLastRun)
                assertFalse(isMissingSaved)
                assertFalse(isMissingLastRun)
                assertNull(repository.getCategory(CategoryKey(kind = MediaKind.MANGA, name = "Missing")))
            }
        }

    @Test
    fun `work category names and ids follow the work and are empty for an unknown work`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val later = queries.insertCategoryRow(name = "Later", kind = MediaKind.MANGA, order = 2)
                val first = queries.insertCategoryRow(name = "First", kind = MediaKind.MANGA, order = 1)
                val work = queries.insertWorkRow(WorkSeed(path = "/a"))

                queries.insertCategoryRow(name = "Unused", kind = MediaKind.MANGA, order = 0)
                queries.attachCategory(workId = work, categoryId = later)
                queries.attachCategory(workId = work, categoryId = first)
                val repository = CategoryRepository(database, dispatcher)

                assertEquals(
                    listOf("First", "Later"),
                    repository.getWorkCategoryNames(WorkKey(sourceId = 1L, path = "/a")),
                )
                assertEquals(emptyList<String>(), repository.getWorkCategoryNames(WorkKey(sourceId = 1L, path = "/x")))
                assertEquals(setOf(later, first), repository.getWorkCategoryIds(WorkKey(sourceId = 1L, path = "/a")))
                assertEquals(emptySet<Long>(), repository.getWorkCategoryIds(WorkKey(sourceId = 1L, path = "/x")))
            }
        }

    @Test
    fun `rearranging category stores positions clears others and clears manga sort`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val categoryId = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)

                queries.updateCategoryRecord(
                    sort_order = 0,
                    flags = 0,
                    manga_sort = "t",
                    parent_name = null,
                    tracker_status = 0,
                    update_interval = 0,
                    update_last_run = 0,
                    date_added = 0,
                    date_modified = 0,
                    name = "Reading",
                    kind = MediaKind.MANGA.name,
                )
                val workA = queries.insertWorkRow(WorkSeed(path = "/a"))
                val workB = queries.insertWorkRow(WorkSeed(path = "/b"))
                val workC = queries.insertWorkRow(WorkSeed(path = "/c"))

                queries.attachCategory(workId = workA, categoryId = categoryId)
                queries.attachCategory(workId = workB, categoryId = categoryId)
                queries.attachCategory(workId = workC, categoryId = categoryId)
                val repository = CategoryRepository(database, dispatcher)
                val key = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
                val keyA = WorkKey(sourceId = 1L, path = "/a")
                val keyB = WorkKey(sourceId = 1L, path = "/b")
                val keyC = WorkKey(sourceId = 1L, path = "/c")
                val isRearranged = repository.rearrangeCategory(key = key, orderedWorkKeys = listOf(keyC, keyA))
                val isMissing =
                    repository.rearrangeCategory(
                        key = CategoryKey(kind = MediaKind.MANGA, name = "Missing"),
                        orderedWorkKeys = listOf(keyA),
                    )
                val snapshot = LibraryRepository(database, dispatcher).fullSnapshot()
                val byKey = snapshot.works.associateBy { record -> record.work.key }

                assertTrue(isRearranged)
                assertFalse(isMissing)
                assertEquals(0, byKey.getValue(keyC).categoryPositions.getValue(key))
                assertEquals(1, byKey.getValue(keyA).categoryPositions.getValue(key))
                assertEquals(emptyMap<CategoryKey, Int>(), byKey.getValue(keyB).categoryPositions)
                assertNull(snapshot.categories.single().mangaSort)
            }
        }

    @Test
    fun `saving sorted category clears manual positions and clearing sort keeps them cleared`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val categoryId = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)
                val workA = queries.insertWorkRow(WorkSeed(path = "/a"))
                val workB = queries.insertWorkRow(WorkSeed(path = "/b"))

                queries.attachCategory(workId = workA, categoryId = categoryId)
                queries.attachCategory(workId = workB, categoryId = categoryId)
                val repository = CategoryRepository(database, dispatcher)
                val library = LibraryRepository(database, dispatcher)
                val key = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
                val keyA = WorkKey(sourceId = 1L, path = "/a")
                val keyB = WorkKey(sourceId = 1L, path = "/b")

                repository.rearrangeCategory(key = key, orderedWorkKeys = listOf(keyA, keyB))
                repository.saveCategory(key, checkNotNull(repository.getCategory(key)).copy(flags = 1))
                val manualPositions =
                    library
                        .fullSnapshot()
                        .works
                        .associate { record -> record.work.key to record.categoryPositions }

                val isSorted =
                    repository.saveCategory(key, checkNotNull(repository.getCategory(key)).copy(mangaSort = 'a'))
                val sortedPositions =
                    library
                        .fullSnapshot()
                        .works
                        .associate { record -> record.work.key to record.categoryPositions }

                val isManualAgain =
                    repository.saveCategory(
                        key = key,
                        record = checkNotNull(repository.getCategory(key)).copy(mangaSort = null),
                    )
                val reopened = library.fullSnapshot()

                assertTrue(isSorted)
                assertTrue(isManualAgain)
                assertEquals(mapOf(keyA to mapOf(key to 0), keyB to mapOf(key to 1)), manualPositions)
                assertEquals(mapOf(keyA to emptyMap(), keyB to emptyMap<CategoryKey, Int>()), sortedPositions)
                assertTrue(reopened.works.all { record -> record.categoryPositions.isEmpty() })
                assertNull(reopened.categories.single().mangaSort)
            }
        }
}
