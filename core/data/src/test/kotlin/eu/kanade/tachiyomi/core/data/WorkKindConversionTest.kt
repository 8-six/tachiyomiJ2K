package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** A local EPUB book saved as a manga before Local gave books the novel kind moves to the novels with its data. */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkKindConversionTest {
    private val key = WorkKey(sourceId = 0L, path = "Book")

    @Test
    fun `converting keeps the work's rows and moves its categories to novel categories of the same name`() =
        withDatabase { database, editor ->
            val queries = database.libraryQueries
            val workId = queries.insertWorkRow(WorkSeed(sourceId = 0L, path = "Book"))
            val shelf = queries.insertCategoryRow(name = "Shelf", kind = MediaKind.MANGA, mangaSort = 'b')
            val reading = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)
            val existingNovel = queries.insertCategoryRow(name = "reading", kind = MediaKind.NOVEL, order = 4L)
            val otherId = queries.insertWorkRow(WorkSeed(sourceId = 9L, path = "/other", kind = MediaKind.NOVEL))

            queries.insertWorkCategoryWithPosition(work_id = workId, category_id = shelf, position = 3L)
            queries.insertWorkCategoryWithPosition(work_id = workId, category_id = reading, position = 0L)
            queries.insertWorkCategoryWithPosition(work_id = otherId, category_id = existingNovel, position = 5L)
            queries.insertChapterRow(workId, ChapterSeed(path = "c1", position = 0L, isRead = true))
            queries.insertChapterRow(workId, ChapterSeed(path = "c2", sourceOrder = 1L, isBookmarked = true))
            queries.insertHistoryRow(workId = workId, chapterPath = "c1", lastRead = 42L, readDuration = 7L)
            queries.insertTrackingRow(workId = workId, syncId = 2L, status = 3L)

            assertEquals(listOf(key), editor.kinds.unlockedWorks(sourceId = 0L, kind = MediaKind.MANGA))
            assertTrue(editor.kinds.convert(key, from = MediaKind.MANGA, to = MediaKind.NOVEL))

            val work = queries.workByKey(source_id = 0L, path = "Book").executeAsOne()
            val memberships = queries.categoriesByWork(work_id = workId).executeAsList()
            val newShelf = memberships.single { row -> row.name == "Shelf" }

            assertEquals(workId, work.id)
            assertEquals(MediaKind.NOVEL.name, work.kind)
            assertEquals(listOf(MediaKind.NOVEL.name, MediaKind.NOVEL.name), memberships.map { row -> row.kind })
            assertEquals(3L, newShelf.position)
            assertEquals("b", newShelf.manga_sort)
            assertEquals(5L, newShelf.sort_order)
            // The existing novel category already orders a work; the converted one goes after it.
            assertEquals(6L, memberships.single { row -> row.id == existingNovel }.position)
            assertEquals(
                listOf("c1" to true, "c2" to false),
                queries.chapters(work_id = workId).executeAsList().map { row -> row.path to row.read },
            )
            assertTrue(queries.chapterByKey(work_id = workId, path = "c2").executeAsOne().bookmarked)
            assertEquals(
                42L to 7L,
                queries
                    .historyByWork(workId)
                    .executeAsList()
                    .single()
                    .let { it.last_read to it.read_duration },
            )
            assertEquals(
                3L,
                queries
                    .trackingByWork(workId)
                    .executeAsList()
                    .single()
                    .status,
            )
            assertEquals(emptyList<WorkKey>(), editor.kinds.unlockedWorks(sourceId = 0L, kind = MediaKind.MANGA))
        }

    @Test
    fun `converting twice, a missing work, a locked work and a merge member change nothing`() =
        withDatabase { database, editor ->
            val queries = database.libraryQueries
            val workId = queries.insertWorkRow(WorkSeed(sourceId = 0L, path = "Book"))
            val lockedKey = WorkKey(sourceId = 0L, path = "Locked")
            val lockedId = queries.insertWorkRow(WorkSeed(sourceId = 0L, path = "Locked"))
            val memberKey = WorkKey(sourceId = 0L, path = "Member")
            val memberId = queries.insertWorkRow(WorkSeed(sourceId = 0L, path = "Member"))
            val mergeId = queries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/merge"))

            queries.updateWorkContentTypeLocked(content_type_locked = true, id = lockedId)
            queries.insertMergedMember(
                merge_id = mergeId,
                work_id = memberId,
                priority = 0,
                is_info = true,
                get_chapter_updates = true,
            )

            assertEquals(listOf(key, memberKey), editor.kinds.unlockedWorks(sourceId = 0L, kind = MediaKind.MANGA))
            assertTrue(editor.kinds.convert(key, from = MediaKind.MANGA, to = MediaKind.NOVEL))
            assertFalse(editor.kinds.convert(key, from = MediaKind.MANGA, to = MediaKind.NOVEL))
            assertFalse(editor.kinds.convert(WorkKey(0L, "Gone"), from = MediaKind.MANGA, to = MediaKind.NOVEL))
            assertFalse(editor.kinds.convert(lockedKey, from = MediaKind.MANGA, to = MediaKind.NOVEL))
            assertFalse(editor.kinds.convert(memberKey, from = MediaKind.MANGA, to = MediaKind.NOVEL))
            assertEquals(MediaKind.NOVEL.name, queries.workByKey(0L, "Book").executeAsOne().kind)
            assertEquals(MediaKind.MANGA.name, queries.workByKey(0L, "Locked").executeAsOne().kind)
            assertEquals(MediaKind.MANGA.name, queries.workByKey(0L, "Member").executeAsOne().kind)
            assertEquals(workId, queries.workByKey(0L, "Book").executeAsOne().id)
        }

    @Test
    fun `reading as a kind converts even a locked work, locks it and leaves merges alone`() =
        withDatabase { database, editor ->
            val queries = database.libraryQueries
            val lockedId = queries.insertWorkRow(WorkSeed(sourceId = 0L, path = "Locked"))
            val lockedKey = WorkKey(sourceId = 0L, path = "Locked")
            val shelf = queries.insertCategoryRow(name = "Shelf", kind = MediaKind.MANGA)
            val memberId = queries.insertWorkRow(WorkSeed(sourceId = 0L, path = "Member"))
            val mergeId = queries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/merge"))

            queries.updateWorkContentTypeLocked(content_type_locked = true, id = lockedId)
            queries.insertWorkCategoryWithPosition(work_id = lockedId, category_id = shelf, position = 0L)
            queries.insertMergedMember(
                merge_id = mergeId,
                work_id = memberId,
                priority = 0,
                is_info = true,
                get_chapter_updates = true,
            )

            assertTrue(editor.kinds.readAs(lockedKey, MediaKind.NOVEL))
            val converted = queries.workByKey(0L, "Locked").executeAsOne()

            assertEquals(MediaKind.NOVEL.name, converted.kind)
            assertTrue(converted.content_type_locked)
            assertEquals(
                listOf(MediaKind.NOVEL.name),
                queries.categoriesByWork(work_id = lockedId).executeAsList().map { row -> row.kind },
            )
            // The start repair skips the locked work from now on.
            assertEquals(emptyList<WorkKey>(), editor.kinds.unlockedWorks(sourceId = 0L, kind = MediaKind.NOVEL))

            assertFalse(editor.kinds.readAs(key, MediaKind.MANGA))
            queries.insertWorkRow(WorkSeed(sourceId = 0L, path = "Book"))
            assertTrue(editor.kinds.readAs(key, MediaKind.MANGA))
            val sameKind = queries.workByKey(0L, "Book").executeAsOne()

            assertEquals(MediaKind.MANGA.name, sameKind.kind)
            assertTrue(sameKind.content_type_locked)

            assertTrue(editor.kinds.readAs(lockedKey, MediaKind.MANGA))
            assertEquals(MediaKind.MANGA.name, queries.workByKey(0L, "Locked").executeAsOne().kind)
            assertFalse(editor.kinds.readAs(WorkKey(sourceId = 0L, path = "Member"), MediaKind.NOVEL))
            assertEquals(MediaKind.MANGA.name, queries.workByKey(0L, "Member").executeAsOne().kind)
        }

    @Test
    fun `the locked kind is the picked kind of a locked work and null otherwise`() =
        withDatabase { database, editor ->
            val queries = database.libraryQueries

            queries.insertWorkRow(WorkSeed(sourceId = 0L, path = "Book"))
            assertEquals(null, editor.kinds.lockedKind(key))
            assertEquals(null, editor.kinds.lockedKind(WorkKey(sourceId = 0L, path = "Gone")))

            assertTrue(editor.kinds.readAs(key, MediaKind.NOVEL))
            assertEquals(MediaKind.NOVEL, editor.kinds.lockedKind(key))

            assertTrue(editor.kinds.readAs(key, MediaKind.MANGA))
            assertEquals(MediaKind.MANGA, editor.kinds.lockedKind(key))
        }

    private fun withDatabase(block: suspend TestScope.(TachiDatabase, LibraryEditingRepository) -> Unit): TestResult =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                block(database, LibraryEditingRepository(database, StandardTestDispatcher(testScheduler)))
            }
        }
}
