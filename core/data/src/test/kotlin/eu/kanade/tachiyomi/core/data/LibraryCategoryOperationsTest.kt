package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

// detekt's ImplicitUnitReturnType skips @Test but flags @ParameterizedTest,
// while tachi-testing requires runTest as an expression body.
@Suppress("ImplicitUnitReturnType")
@OptIn(ExperimentalCoroutinesApi::class)
class LibraryCategoryOperationsTest {
    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `create rejects duplicates and blank names and appends order`(kind: MediaKind) =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val editor = LibraryEditingRepository(database, dispatcher)
                val isCreated = editor.createCategory("Reading", kind)
                val hasDuplicate = editor.createCategory("Reading", kind)
                val hasCaseDuplicate = editor.createCategory("rEADING", kind)
                val isBlank = editor.createCategory("  ", kind)
                val isSecondCreated = editor.createCategory("Later", kind)
                val categories = database.libraryQueries.categories().executeAsList()

                assertTrue(isCreated)
                assertFalse(hasDuplicate)
                assertFalse(hasCaseDuplicate)
                assertFalse(isBlank)
                assertTrue(isSecondCreated)
                assertEquals(listOf("Reading", "Later"), categories.map { it.name })
                assertEquals(listOf(0L, 1L), categories.map { it.sort_order })
            }
        }

    @Test
    fun `same category name can exist for manga and novel`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val editor = LibraryEditingRepository(database, dispatcher)
                val isMangaCreated = editor.createCategory("Reading", MediaKind.MANGA)
                val isNovelCreated = editor.createCategory("Reading", MediaKind.NOVEL)

                assertTrue(isMangaCreated)
                assertTrue(isNovelCreated)
                assertEquals(
                    setOf("MANGA", "NOVEL"),
                    database.libraryQueries
                        .categories()
                        .executeAsList()
                        .map { it.kind }
                        .toSet(),
                )
            }
        }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `rename updates memberships and rejects conflicts`(kind: MediaKind) =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)
                val workId = queries.insertWorkRow(WorkSeed(kind = kind))

                editor.createCategory("Reading", kind)
                editor.createCategory("Later", kind)
                val readingId = queries.categoryByNameKind(name = "Reading", kind = kind.name).executeAsOne().id

                queries.attachCategory(workId = workId, categoryId = readingId)
                val isRenamed =
                    editor.renameCategory(
                        key = CategoryKey(kind = kind, name = "Reading"),
                        newName = "Started",
                    )
                val hasConflict =
                    editor.renameCategory(
                        key = CategoryKey(kind = kind, name = "Started"),
                        newName = "Later",
                    )
                val hasCaseConflict =
                    editor.renameCategory(key = CategoryKey(kind = kind, name = "Started"), newName = "later")
                val isRecased =
                    editor.renameCategory(key = CategoryKey(kind = kind, name = "Later"), newName = "LATER")
                val isMissing =
                    editor.renameCategory(key = CategoryKey(kind = kind, name = "Missing"), newName = "Other")
                val isBlank =
                    editor.renameCategory(key = CategoryKey(kind = kind, name = "Started"), newName = " ")
                val category =
                    LibraryRepository(database, dispatcher)
                        .getLibraryEntries()
                        .single()
                        .details
                        .category

                assertTrue(isRenamed)
                assertFalse(hasConflict)
                assertFalse(hasCaseConflict)
                assertTrue(isRecased)
                assertFalse(isMissing)
                assertFalse(isBlank)
                assertEquals("Started", category?.name)
                assertEquals(
                    listOf("Started", "LATER"),
                    queries
                        .categories()
                        .executeAsList()
                        .map { it.name },
                )
            }
        }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `remove deletes category and memberships while keeping the work`(kind: MediaKind) =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)
                val workId = queries.insertWorkRow(WorkSeed(kind = kind))
                val categoryId = queries.insertCategoryRow(name = "Reading", kind = kind)

                queries.attachCategory(workId = workId, categoryId = categoryId)
                val removed = editor.removeCategory(CategoryKey(kind = kind, name = "Reading"))
                val removedAgain = editor.removeCategory(CategoryKey(kind = kind, name = "Reading"))
                val entry = LibraryRepository(database, dispatcher).getLibraryEntries().single()

                assertEquals(CategoryKey(kind = kind, name = "Reading"), removed?.key)
                assertNull(removedAgain)
                assertEquals(0L, queries.workCategoryCount(work_id = workId, category_id = categoryId).executeAsOne())
                assertEquals(0, queries.categories().executeAsList().size)
                assertNull(entry.details.category)
            }
        }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `restoring a removed category brings back its id, order, settings and works`(kind: MediaKind) =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)
                val workId = queries.insertWorkRow(WorkSeed(kind = kind))

                queries.insertCategoryRow(name = "First", kind = kind)
                val categoryId = queries.insertCategoryRow(name = "Reading", kind = kind)
                val key = CategoryKey(kind = kind, name = "Reading")

                queries.attachCategory(workId = workId, categoryId = categoryId)
                queries.updateWorkCategoryPosition(position = 4L, work_id = workId, category_id = categoryId)
                queries.updateCategoryOrder(sort_order = 7L, id = categoryId)
                val before = queries.categoryByNameKind(name = "Reading", kind = kind.name).executeAsOne()
                val removed = requireNotNull(editor.removeCategory(key))
                val isRestored = editor.restoreCategory(removed)
                val isRestoredTwice = editor.restoreCategory(removed)
                val after = queries.categoryByNameKind(name = "Reading", kind = kind.name).executeAsOne()
                val members = queries.categoryMembers(category_id = categoryId).executeAsList()

                assertTrue(isRestored)
                assertFalse(isRestoredTwice)
                assertEquals(before, after)
                assertEquals(listOf(workId to 4L), members.map { it.work_id to it.position })
            }
        }

    @Test
    fun `reordering updates only the given kind and rejects incomplete lists`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)

                queries.insertCategoryRow(name = "A", kind = MediaKind.MANGA, order = 0L)
                queries.insertCategoryRow(name = "B", kind = MediaKind.MANGA, order = 1L)
                queries.insertCategoryRow(name = "C", kind = MediaKind.MANGA, order = 2L)
                queries.insertCategoryRow(name = "X", kind = MediaKind.NOVEL, order = 5L)
                val isReordered = editor.reorderCategories(MediaKind.MANGA, listOf("C", "A", "B"))
                val isIncomplete = editor.reorderCategories(MediaKind.MANGA, listOf("C", "A"))
                val isDuplicated = editor.reorderCategories(MediaKind.MANGA, listOf("C", "A", "A"))
                val isUnknown = editor.reorderCategories(MediaKind.MANGA, listOf("C", "A", "Z"))
                val mangaOrders =
                    queries
                        .categories()
                        .executeAsList()
                        .filter { it.kind == MediaKind.MANGA.name }
                        .associate { it.name to it.sort_order }

                val novelOrder =
                    queries
                        .categories()
                        .executeAsList()
                        .single { it.kind == MediaKind.NOVEL.name }
                        .sort_order

                assertTrue(isReordered)
                assertFalse(isIncomplete)
                assertFalse(isDuplicated)
                assertFalse(isUnknown)
                assertEquals(mapOf("C" to 0L, "A" to 1L, "B" to 2L), mangaOrders)
                assertEquals(5L, novelOrder)
            }
        }

    @Test
    fun `category details refuse a cycle and follow a renamed parent`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val editor = LibraryEditingRepository(database, dispatcher)
                val kind = MediaKind.MANGA

                editor.createCategory("Shounen", kind)
                editor.createCategory("Reading", kind)
                val isChildSet =
                    editor.setCategoryDetails(
                        key = CategoryKey(kind = kind, name = "Reading"),
                        details = CategoryDetails(parentName = "Shounen", trackerStatus = 1, updateInterval = 12),
                    )
                val isCycleSet =
                    editor.setCategoryDetails(
                        key = CategoryKey(kind = kind, name = "Shounen"),
                        details = CategoryDetails(parentName = "Reading"),
                    )
                val isSelfSet =
                    editor.setCategoryDetails(
                        key = CategoryKey(kind = kind, name = "Shounen"),
                        details = CategoryDetails(parentName = "Shounen"),
                    )

                editor.renameCategory(CategoryKey(kind = kind, name = "Shounen"), "Action")
                val child =
                    database.libraryQueries
                        .categories()
                        .executeAsList()
                        .first { row -> row.name == "Reading" }

                assertTrue(isChildSet)
                assertFalse(isCycleSet)
                assertFalse(isSelfSet)
                assertEquals("Action", child.parent_name)
                assertEquals(1L, child.tracker_status)
                assertEquals(12L, child.update_interval)
            }
        }

    @Test
    fun `a deleted parent leaves its subcategory at the top level until it is restored`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val editor = LibraryEditingRepository(database, dispatcher)
                val kind = MediaKind.MANGA
                val parentOf = {
                    database.libraryQueries
                        .categories()
                        .executeAsList()
                        .first { row -> row.name == "Reading" }
                        .parent_name
                }

                editor.createCategory("Shounen", kind)
                editor.createCategory("Reading", kind)
                editor.setCategoryDetails(CategoryKey(kind, "Reading"), CategoryDetails(parentName = "Shounen"))
                val removed = requireNotNull(editor.removeCategory(CategoryKey(kind = kind, name = "Shounen")))
                val afterDelete = parentOf()

                editor.restoreCategory(removed)

                assertNull(afterDelete)
                assertEquals("Shounen", parentOf())
            }
        }

    @Test
    fun `subcategories are listed right after their parent, with the saved numbers in that order`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val editor = LibraryEditingRepository(database, dispatcher)
                val categories = CategoryRepository(database, dispatcher)
                val kind = MediaKind.MANGA

                listOf("Reading", "Later", "Weekly").forEach { name -> editor.createCategory(name, kind) }
                editor.setCategoryDetails(CategoryKey(kind, "Weekly"), CategoryDetails(parentName = "Reading"))
                val listed = categories.getLibraryCategories(kind)
                val records = categories.getCategories(kind).map { record -> record.name }

                assertEquals(listOf("Reading" to 0, "Weekly" to 1, "Later" to 2), listed.map { it.name to it.order })
                assertEquals(listOf("Reading", "Weekly", "Later"), records)
            }
        }
}
