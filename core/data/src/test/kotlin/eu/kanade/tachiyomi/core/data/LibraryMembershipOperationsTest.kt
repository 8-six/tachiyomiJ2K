package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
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
class LibraryMembershipOperationsTest {
    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `moving a work between categories replaces membership and rejects invalid moves`(kind: MediaKind) =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)
                val workId = queries.insertWorkRow(WorkSeed(kind = kind))
                val aId = queries.insertCategoryRow(name = "A", kind = kind)
                val bId = queries.insertCategoryRow(name = "B", kind = kind)

                queries.insertCategoryRow(name = "C", kind = kind)
                queries.attachCategory(workId = workId, categoryId = aId)
                val key = WorkKey(sourceId = 1L, path = "/work")
                val a = CategoryKey(kind = kind, name = "A")
                val b = CategoryKey(kind = kind, name = "B")
                val c = CategoryKey(kind = kind, name = "C")
                val isMoved = editor.moveWork(key, from = a, to = b)
                val membershipsInA = queries.workCategoryCount(work_id = workId, category_id = aId).executeAsOne()
                val membershipsInB = queries.workCategoryCount(work_id = workId, category_id = bId).executeAsOne()
                val isMovedFromFormerCategory = editor.moveWork(key, from = a, to = c)
                val isMovedMissingWork =
                    editor.moveWork(WorkKey(sourceId = 1L, path = "/missing"), from = a, to = b)
                val isMovedMissingCategory =
                    editor.moveWork(key, from = b, to = CategoryKey(kind = kind, name = "Missing"))
                val otherKind =
                    when (kind) {
                        MediaKind.MANGA -> MediaKind.NOVEL
                        MediaKind.NOVEL -> MediaKind.MANGA
                    }

                val isMovedWrongKind =
                    editor.moveWork(key, from = b, to = CategoryKey(kind = otherKind, name = "Other"))
                val isMovedSame = editor.moveWork(key, from = b, to = b)
                val category =
                    LibraryRepository(database, dispatcher)
                        .getLibraryEntries()
                        .single()
                        .details
                        .category

                assertTrue(isMoved)
                assertEquals(0L, membershipsInA)
                assertEquals(1L, membershipsInB)
                assertFalse(isMovedFromFormerCategory)
                assertFalse(isMovedMissingWork)
                assertFalse(isMovedMissingCategory)
                assertFalse(isMovedWrongKind)
                assertTrue(isMovedSame)
                assertEquals("B", category?.name)
            }
        }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `moving a work to uncategorized and back updates the category`(kind: MediaKind) =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)
                val workId = queries.insertWorkRow(WorkSeed(kind = kind))
                val categoryId = queries.insertCategoryRow(name = "A", kind = kind)

                queries.attachCategory(workId = workId, categoryId = categoryId)
                val key = WorkKey(sourceId = 1L, path = "/work")
                val category = CategoryKey(kind = kind, name = "A")
                val isUncategorized = editor.moveWork(key, from = category, to = null)
                val uncategorized =
                    LibraryRepository(database, dispatcher)
                        .getLibraryEntries()
                        .single()
                        .details
                        .category
                val isRecategorized = editor.moveWork(key, from = null, to = category)
                val recategorized =
                    LibraryRepository(database, dispatcher)
                        .getLibraryEntries()
                        .single()
                        .details
                        .category

                assertTrue(isUncategorized)
                assertNull(uncategorized)
                assertTrue(isRecategorized)
                assertEquals("A", recategorized?.name)
            }
        }

    @Test
    fun `editing work categories keeps manual positions of continuing associations`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)
                val categories = CategoryRepository(database, dispatcher)
                val workId = queries.insertWorkRow(WorkSeed())
                val aId = queries.insertCategoryRow(name = "A", kind = MediaKind.MANGA)
                val bId = queries.insertCategoryRow(name = "B", kind = MediaKind.MANGA)

                queries.insertCategoryRow(name = "C", kind = MediaKind.MANGA)
                queries.attachCategory(workId = workId, categoryId = aId)
                queries.attachCategory(workId = workId, categoryId = bId)
                val key = WorkKey(sourceId = 1L, path = "/work")
                val a = CategoryKey(kind = MediaKind.MANGA, name = "A")
                val b = CategoryKey(kind = MediaKind.MANGA, name = "B")
                val c = CategoryKey(kind = MediaKind.MANGA, name = "C")

                categories.rearrangeCategory(key = a, orderedWorkKeys = listOf(key))
                categories.rearrangeCategory(key = b, orderedWorkKeys = listOf(key))
                val isMovedWithinA = editor.moveWork(key, from = a, to = a)
                val isMovedToC = editor.moveWork(key, from = b, to = c)
                val snapshot = LibraryRepository(database, dispatcher).fullSnapshot()
                val record = snapshot.works.single()

                assertTrue(isMovedWithinA)
                assertTrue(isMovedToC)
                assertEquals(setOf(a, c), record.categoryKeys.toSet())
                assertEquals(mapOf(a to 0), record.categoryPositions)
            }
        }

    @Test
    fun `adding a new work inserts it with categories and favorite set`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)

                queries.insertCategoryRow(name = "Reading", kind = MediaKind.NOVEL)
                val work =
                    Work(
                        key = WorkKey(sourceId = 9L, path = "/novel"),
                        title = "Novel",
                        kind = MediaKind.NOVEL,
                        isFavorite = false,
                    )
                val isAdded =
                    editor.addToLibrary(
                        work = work,
                        categories = listOf(CategoryKey(kind = MediaKind.NOVEL, name = "Reading")),
                    )
                val stored = queries.workByKey(source_id = 9L, path = "/novel").executeAsOne()
                val entry = LibraryRepository(database, dispatcher).getLibraryEntries().single()

                assertTrue(isAdded)
                assertTrue(stored.favorite)
                assertEquals("NOVEL", stored.kind)
                assertEquals(work.key, entry.key)
                assertEquals("Reading", entry.details.category?.name)
                assertEquals(0, entry.totalChapters)
                assertEquals(0, entry.bookmarkCount)
            }
        }

    @Test
    fun `adding an existing non-favorite work keeps its chapters history and metadata`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)
                val workId =
                    queries.insertWorkRow(
                        WorkSeed(
                            sourceId = 3L,
                            path = "/existing",
                            title = "Existing",
                            isFavorite = false,
                            author = "Author",
                        ),
                    )

                queries.insertChapterRow(
                    workId = workId,
                    seed = ChapterSeed(path = "/ch1", position = 5L, isRead = true),
                )
                queries.insertHistoryRow(workId = workId, chapterPath = "/ch1", lastRead = 50L)
                val work =
                    Work(
                        key = WorkKey(sourceId = 3L, path = "/existing"),
                        title = "Existing",
                        kind = MediaKind.MANGA,
                        isFavorite = true,
                    )
                val isAdded = editor.addToLibrary(work)
                val stored = queries.workByKey(source_id = 3L, path = "/existing").executeAsOne()
                val entry = LibraryRepository(database, dispatcher).getLibraryEntries().single()

                assertTrue(isAdded)
                assertTrue(stored.favorite)
                assertEquals("Author", stored.author)
                assertEquals(1, entry.readCount)
                assertEquals(50L, entry.details.activity.lastReadAt)
                assertEquals("/ch1", queries.chapterByKey(work_id = workId, path = "/ch1").executeAsOne().path)
            }
        }

    @Test
    fun `adding a work dates it, and adding it again keeps the first date`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)
                val browsed =
                    Work(
                        key = WorkKey(sourceId = 3L, path = "/browsed"),
                        title = "Browsed",
                        kind = MediaKind.MANGA,
                        isFavorite = false,
                    )

                fun dateOf(work: Work) =
                    queries.workByKey(source_id = work.key.sourceId, path = work.key.path).executeAsOne().date_added

                queries.insertWorkRow(WorkSeed(sourceId = 3L, path = "/browsed", isFavorite = false))
                val start = System.currentTimeMillis()

                editor.addToLibrary(browsed)
                val added = dateOf(browsed)

                queries.updateWorkDateAdded(
                    date_added = 7L,
                    id = queries.workByKey(source_id = 3L, path = "/browsed").executeAsOne().id,
                )
                editor.addToLibrary(browsed)
                val unseen = browsed.copy(key = WorkKey(sourceId = 3L, path = "/unseen"))

                editor.addToLibrary(unseen)

                assertTrue(added >= start)
                assertEquals(7L, dateOf(browsed))
                assertTrue(dateOf(unseen) >= start)
            }
        }

    @Test
    fun `adding rejects kind conflicts and unknown categories without changing rows`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)

                queries.insertWorkRow(
                    WorkSeed(sourceId = 4L, path = "/conflict", kind = MediaKind.MANGA, isFavorite = false),
                )
                queries.insertCategoryRow(name = "Manga cat", kind = MediaKind.MANGA)
                val hasConflict =
                    editor.addToLibrary(
                        work =
                            Work(
                                key = WorkKey(sourceId = 4L, path = "/conflict"),
                                title = "Changed",
                                kind = MediaKind.NOVEL,
                                isFavorite = true,
                            ),
                    )
                val isMissingCategory =
                    editor.addToLibrary(
                        work =
                            Work(
                                key = WorkKey(5L, "/new"),
                                title = "New",
                                kind = MediaKind.MANGA,
                                isFavorite = true,
                            ),
                        categories = listOf(CategoryKey(kind = MediaKind.MANGA, name = "Missing")),
                    )
                val isWrongKindCategory =
                    editor.addToLibrary(
                        work =
                            Work(
                                key = WorkKey(6L, "/new"),
                                title = "New",
                                kind = MediaKind.MANGA,
                                isFavorite = true,
                            ),
                        categories = listOf(CategoryKey(kind = MediaKind.NOVEL, name = "Manga cat")),
                    )

                assertFalse(hasConflict)
                assertFalse(isMissingCategory)
                assertFalse(isWrongKindCategory)
                assertFalse(queries.workByKey(source_id = 4L, path = "/conflict").executeAsOne().favorite)
                assertNull(queries.workByKey(source_id = 5L, path = "/new").executeAsOneOrNull())
                assertNull(queries.workByKey(source_id = 6L, path = "/new").executeAsOneOrNull())
            }
        }

    @Test
    fun `removing from library clears favorite and memberships while keeping progress`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editor = LibraryEditingRepository(database, dispatcher)
                val workId = queries.insertWorkRow(WorkSeed(sourceId = 8L, path = "/work"))
                val categoryId = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)

                queries.attachCategory(workId = workId, categoryId = categoryId)
                queries.insertChapterRow(workId = workId, seed = ChapterSeed(path = "/ch1", isRead = true))
                queries.insertHistoryRow(workId = workId, chapterPath = "/ch1", lastRead = 70L)
                val key = WorkKey(sourceId = 8L, path = "/work")
                val category = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
                val isRemoved = editor.removeFromLibrary(key)
                val membershipsAfterRemove =
                    queries.workCategoryCount(work_id = workId, category_id = categoryId).executeAsOne()
                val isMissing = editor.removeFromLibrary(WorkKey(sourceId = 8L, path = "/missing"))
                val stored = queries.workByKey(source_id = 8L, path = "/work").executeAsOne()
                val isReadded =
                    editor.addToLibrary(
                        work = Work(key = key, title = "Work", kind = MediaKind.MANGA, isFavorite = true),
                        categories = listOf(category),
                    )
                val entry = LibraryRepository(database, dispatcher).getLibraryEntries().single()

                assertTrue(isRemoved)
                assertFalse(isMissing)
                assertFalse(stored.favorite)
                assertEquals(0L, membershipsAfterRemove)
                assertTrue(isReadded)
                assertEquals(1, entry.readCount)
                assertEquals(70L, entry.details.activity.lastReadAt)
                assertEquals("Reading", entry.details.category?.name)
                assertTrue(queries.chapterByKey(work_id = workId, path = "/ch1").executeAsOne().read)
            }
        }
}
