package eu.kanade.tachiyomi.core.data.legacy

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.RestoreIssue
import eu.kanade.tachiyomi.core.data.SearchMetadataRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

@OptIn(ExperimentalCoroutinesApi::class)
class LegacyDatabaseImportIgnoredTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `invalid categories works chapters memberships and history are ignored and reported`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                seedInvalidStructure(fixture)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)

                assertEquals(
                    LegacyImportCheck.Available(version = 30, works = 6, categories = 13),
                    legacy.check(),
                )
                val report = (legacy.importLibrary() as LegacyImportResult.Imported).report
                val snapshot = library.fullSnapshot()

                assertEquals(3, report.works)
                assertEquals(10, report.categories)
                assertEquals(3, report.chapters)
                assertEquals(1, report.history)
                assertEquals(0, report.tracks)
                assertEquals(0, report.highlights)
                assertEquals(0, report.mergedMembers)
                assertEquals(0, report.searchMetadata)
                assertEquals(23, report.ignored.size)
                assertStructureIssues(report.ignored)
                assertStructureSnapshot(snapshot)
            }
        }

    @Test
    fun `invalid tracking highlights merged members and search metadata are ignored and reported`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture ->
                seedInvalidRelations(fixture)
            }

            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)

                val report = (legacy.importLibrary() as LegacyImportResult.Imported).report
                val snapshot = library.fullSnapshot()
                val searchMetadata =
                    SearchMetadataRepository(database, dispatcher)
                        .getSearchMetadata(WorkKey(sourceId = 1L, path = "/w1"))

                assertEquals(3, report.works)
                assertEquals(1, report.categories)
                assertEquals(2, report.chapters)
                assertEquals(0, report.history)
                assertEquals(1, report.tracks)
                assertEquals(1, report.highlights)
                assertEquals(1, report.mergedMembers)
                assertEquals(1, report.searchMetadata)
                assertEquals(0, report.omittedPluginStorageEntries)
                assertEquals(
                    listOf(LegacyImportLimitation.CUSTOM_INFO_AND_COVERS, LegacyImportLimitation.NOVEL_PLUGIN_STORAGE),
                    report.limitations,
                )
                assertEquals(19, report.ignored.size)
                assertRelationIssues(report.ignored)
                assertRelationSnapshot(snapshot = snapshot, searchMetadataCount = searchMetadata?.extraVersion)
            }
        }

    private fun seedInvalidStructure(fixture: LegacyDatabaseFixture) {
        seedStructureCategories(fixture)
        seedStructureWorks(fixture)
        seedStructureChapters(fixture)
        seedStructureRelations(fixture)
    }

    private fun seedStructureCategories(fixture: LegacyDatabaseFixture) {
        fixture.insert("categories", "_id" to 1L, "name" to "Valid", "manga_order" to "a")
        fixture.insert("categories", "_id" to 2L, "name" to "")
        fixture.insert("categories", "_id" to 3L, "name" to "Valid")
        fixture.insert("categories", "_id" to 4L, "name" to "Unknown", "content_type" to 9)
        fixture.insert("categories", "_id" to 5L, "name" to "Self", "parent_id" to 5L)
        fixture.insert("categories", "_id" to 6L, "name" to "Missing Parent", "parent_id" to 999L)
        fixture.insert("categories", "_id" to 7L, "name" to "Cycle A", "parent_id" to 8L)
        fixture.insert("categories", "_id" to 8L, "name" to "Cycle B", "parent_id" to 7L)
        fixture.insert("categories", "_id" to 9L, "name" to "Wrong Kind Child", "parent_id" to 10L)
        fixture.insert("categories", "_id" to 10L, "name" to "Novel Parent", "content_type" to 1)
        fixture.insert("categories", "_id" to 11L, "name" to "Parent")
        fixture.insert("categories", "_id" to 12L, "name" to "Child", "parent_id" to 11L)
        fixture.insert("categories", "_id" to 13L, "name" to "Manual", "manga_order" to "/10,/11")
    }

    private fun seedStructureWorks(fixture: LegacyDatabaseFixture) {
        fixture.insert("mangas", "_id" to 1L, "source" to 1L, "url" to "/w1", "title" to "Work 1")
        fixture.insert("mangas", "_id" to 2L, "source" to 1L, "url" to "", "title" to "Blank")
        fixture.insert(
            "mangas",
            "_id" to 3L,
            "source" to 1L,
            "url" to "/w3",
            "title" to "Unknown",
            "content_type" to 7,
        )
        fixture.insert("mangas", "_id" to 4L, "source" to 1L, "url" to "/w1", "title" to "Duplicate")
        fixture.insert("mangas", "_id" to 5L, "source" to 2L, "url" to "/w5", "title" to "Work 5")
        fixture.insert("mangas", "_id" to 6L, "source" to 3L, "url" to "/w6", "title" to "Work 6")
    }

    private fun seedStructureChapters(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "chapters",
            "_id" to 1L,
            "manga_id" to 1L,
            "url" to "/c1",
            "name" to "C1",
            "last_page_read" to 5,
        )
        fixture.insert("chapters", "_id" to 2L, "manga_id" to 999L, "url" to "/orphan", "name" to "Orphan")
        fixture.insert("chapters", "_id" to 3L, "manga_id" to 1L, "url" to "", "name" to "Blank")
        fixture.insert("chapters", "_id" to 4L, "manga_id" to 1L, "url" to "/c1", "name" to "Duplicate")
        fixture.insert(
            "chapters",
            "_id" to 5L,
            "manga_id" to 1L,
            "url" to "/neg",
            "name" to "Negative",
            "last_page_read" to -1,
        )
        fixture.insert(
            "chapters",
            "_id" to 6L,
            "manga_id" to 1L,
            "url" to "/c6",
            "name" to "C6",
            "chapter_number" to -5.0,
            "memo" to "bad",
        )
        fixture.insert(
            "chapters",
            "_id" to 7L,
            "manga_id" to 5L,
            "url" to "/c7",
            "name" to "C7",
            "last_page_read" to 1,
        )
    }

    private fun seedStructureRelations(fixture: LegacyDatabaseFixture) {
        fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 1L, "category_id" to 11L)
        fixture.insert("mangas_categories", "_id" to 2L, "manga_id" to 1L, "category_id" to 11L)
        fixture.insert("mangas_categories", "_id" to 3L, "manga_id" to 999L, "category_id" to 11L)
        fixture.insert("mangas_categories", "_id" to 4L, "manga_id" to 1L, "category_id" to 999L)
        fixture.insert("mangas_categories", "_id" to 5L, "manga_id" to 1L, "category_id" to 10L)
        fixture.insert(
            "history",
            "history_id" to 1L,
            "history_chapter_id" to 1L,
            "history_last_read" to 10L,
            "history_time_read" to 20L,
        )
        fixture.insert("history", "history_id" to 2L, "history_chapter_id" to 999L)
        fixture.insert(
            "history",
            "history_id" to 3L,
            "history_chapter_id" to 1L,
            "history_last_read" to 5L,
            "history_time_read" to 6L,
        )
        fixture.insert(
            "history",
            "history_id" to 4L,
            "history_chapter_id" to 6L,
            "history_last_read" to -1L,
            "history_time_read" to 0L,
        )
    }

    private fun seedInvalidRelations(fixture: LegacyDatabaseFixture) {
        fixture.insert("categories", "_id" to 1L, "name" to "Cat")
        fixture.insert("mangas", "_id" to 1L, "source" to 1L, "url" to "/w1", "title" to "Work 1")
        fixture.insert("mangas", "_id" to 2L, "source" to 1L, "url" to "/w2", "title" to "Work 2")
        fixture.insert("mangas", "_id" to 3L, "source" to 1L, "url" to "/w3", "title" to "Work 3")
        fixture.insert("chapters", "_id" to 1L, "manga_id" to 1L, "url" to "/c1", "name" to "C1")
        fixture.insert("chapters", "_id" to 2L, "manga_id" to 2L, "url" to "/c2", "name" to "C2")
        seedRelationTracking(fixture)
        seedRelationHighlights(fixture)
        seedRelationMerge(fixture)
        fixture.createSearchMetadata()
        seedRelationSearchMetadata(fixture)
    }

    private fun seedRelationTracking(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "manga_sync",
            "_id" to 1L,
            "manga_id" to 1L,
            "sync_id" to 1,
            "remote_id" to 7L,
            "library_id" to null,
            "title" to "Track",
            "last_chapter_read" to 1.0,
            "total_chapters" to 10,
            "status" to 1,
            "score" to 5.0,
        )
        fixture.insert("manga_sync", "_id" to 2L, "manga_id" to 999L, "sync_id" to 1, "title" to "Orphan")
        fixture.insert("manga_sync", "_id" to 3L, "manga_id" to 1L, "sync_id" to 0, "title" to "Zero")
        fixture.insert(
            "manga_sync",
            "_id" to 4L,
            "manga_id" to 1L,
            "sync_id" to 2,
            "title" to "Negative last",
            "last_chapter_read" to -1.0,
        )
        fixture.insert(
            "manga_sync",
            "_id" to 5L,
            "manga_id" to 1L,
            "sync_id" to 3,
            "title" to "Negative total",
            "total_chapters" to -1,
        )
        fixture.execute(
            "INSERT INTO manga_sync (_id, manga_id, sync_id, title, last_chapter_read, score) " +
                "VALUES (6, 1, 4, 'Infinite', 0, 9e999)",
        )
        fixture.insert("manga_sync", "_id" to 7L, "manga_id" to 1L, "sync_id" to 1, "title" to "Duplicate")
    }

    private fun seedRelationHighlights(fixture: LegacyDatabaseFixture) {
        seedRelationValidAndOrphanHighlights(fixture)
        seedRelationInvalidHighlights(fixture)
    }

    private fun seedRelationValidAndOrphanHighlights(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "highlights",
            "_id" to 1L,
            "manga_id" to 1L,
            "chapter_id" to 1L,
            "start_offset" to 0,
            "end_offset" to 5,
            "text" to "ok",
        )
        fixture.insert(
            "highlights",
            "_id" to 2L,
            "manga_id" to 999L,
            "chapter_id" to 1L,
            "start_offset" to 0,
            "end_offset" to 1,
            "text" to "orphan work",
        )
        fixture.insert(
            "highlights",
            "_id" to 3L,
            "manga_id" to 1L,
            "chapter_id" to 999L,
            "start_offset" to 0,
            "end_offset" to 1,
            "text" to "orphan chapter",
        )
        fixture.insert(
            "highlights",
            "_id" to 4L,
            "manga_id" to 1L,
            "chapter_id" to 2L,
            "start_offset" to 0,
            "end_offset" to 1,
            "text" to "other work",
        )
    }

    private fun seedRelationInvalidHighlights(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "highlights",
            "_id" to 5L,
            "manga_id" to 1L,
            "chapter_id" to 1L,
            "start_offset" to 10,
            "end_offset" to 5,
            "text" to "reversed",
        )
        fixture.insert(
            "highlights",
            "_id" to 6L,
            "manga_id" to 1L,
            "chapter_id" to 1L,
            "start_offset" to -1,
            "end_offset" to 5,
            "text" to "negative",
        )
        fixture.insert(
            "highlights",
            "_id" to 7L,
            "manga_id" to 1L,
            "chapter_id" to 1L,
            "start_offset" to 20,
            "end_offset" to 25,
            "text" to " ",
        )
        fixture.insert(
            "highlights",
            "_id" to 8L,
            "manga_id" to 1L,
            "chapter_id" to 1L,
            "start_offset" to 0,
            "end_offset" to 5,
            "text" to "duplicate",
        )
    }

    private fun seedRelationMerge(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "merged_manga",
            "_id" to 1L,
            "merge_id" to 1L,
            "manga_id" to 2L,
            "priority" to 1,
            "is_info_manga" to 0,
            "get_chapter_updates" to 1,
        )
        fixture.insert("merged_manga", "_id" to 2L, "merge_id" to 999L, "manga_id" to 2L)
        fixture.insert("merged_manga", "_id" to 3L, "merge_id" to 1L, "manga_id" to 999L)
        fixture.insert("merged_manga", "_id" to 4L, "merge_id" to 1L, "manga_id" to 1L)
        fixture.insert("merged_manga", "_id" to 5L, "merge_id" to 1L, "manga_id" to 2L)
    }

    private fun seedRelationSearchMetadata(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "search_metadata",
            "manga_id" to 1L,
            "uploader" to "u",
            "extra" to "{}",
            "extra_version" to 1,
        )
        fixture.insert(
            "search_metadata",
            "manga_id" to 999L,
            "uploader" to "orphan",
            "extra" to "{}",
            "extra_version" to 1,
        )
        fixture.insert(
            "search_metadata",
            "manga_id" to 1L,
            "uploader" to "duplicate",
            "extra" to "{}",
            "extra_version" to 2,
        )
    }

    private fun assertStructureIssues(issues: List<RestoreIssue>) {
        assertReasons(
            issues = issues,
            expected =
                listOf(
                    "empty category name" to 1,
                    "duplicate category" to 1,
                    "unknown content type 9" to 1,
                    "category cannot be its own parent" to 1,
                    "missing parent category 999" to 1,
                    "category parent cycle" to 2,
                    "parent category 10 has different kind NOVEL" to 1,
                    "manual manga order list is not imported" to 1,
                    "empty work url" to 1,
                    "unknown content type 7" to 1,
                    "duplicate work" to 1,
                    "orphan chapter for missing work 999" to 1,
                    "empty chapter url" to 1,
                    "duplicate chapter" to 1,
                    "negative chapter position" to 1,
                    "duplicate category membership" to 1,
                    "missing work 999 for category membership" to 1,
                    "missing category 999 for category membership" to 1,
                    "category kind NOVEL differs from work kind MANGA" to 1,
                    "orphan history for missing chapter 999" to 1,
                    "duplicate history" to 1,
                    "negative history value" to 1,
                ),
        )
        assertTrue(
            issues.any { issue ->
                issue.location == "category MANGA:Valid" && issue.reason == "duplicate category"
            },
        )
        assertTrue(
            issues.any { issue ->
                issue.location == "work 1:/w1 category 10" &&
                    issue.reason == "category kind NOVEL differs from work kind MANGA"
            },
        )
        assertTrue(
            issues.any { issue ->
                issue.location == "history 2" && issue.reason == "orphan history for missing chapter 999"
            },
        )
    }

    private fun assertStructureSnapshot(snapshot: LibraryState) {
        val categories = snapshot.categories.associateBy { category -> CategoryKey(category.kind, category.name) }
        val work = snapshot.works.single { record -> record.work.key == WorkKey(1L, "/w1") }
        val chapter6 = work.chapterDetails.single { detail -> detail.path == "/c6" }

        assertEquals(3, snapshot.works.size)
        assertEquals(10, snapshot.categories.size)
        assertNull(categories.getValue(CategoryKey(MediaKind.MANGA, "Self")).parentName)
        assertNull(categories.getValue(CategoryKey(MediaKind.MANGA, "Missing Parent")).parentName)
        assertNull(categories.getValue(CategoryKey(MediaKind.MANGA, "Cycle A")).parentName)
        assertNull(categories.getValue(CategoryKey(MediaKind.MANGA, "Cycle B")).parentName)
        assertNull(categories.getValue(CategoryKey(MediaKind.MANGA, "Wrong Kind Child")).parentName)
        assertEquals("Parent", categories.getValue(CategoryKey(MediaKind.MANGA, "Child")).parentName)
        assertEquals("Manual", categories.getValue(CategoryKey(MediaKind.MANGA, "Manual")).name)
        assertNull(categories.getValue(CategoryKey(MediaKind.MANGA, "Manual")).mangaSort)
        assertEquals(listOf(CategoryKey(MediaKind.MANGA, "Parent")), work.categoryKeys)
        assertEquals(setOf("/c1", "/c6"), work.chapters.map { chapter -> chapter.path }.toSet())
        assertNull(chapter6.chapterNumber)
        assertEquals("{}", chapter6.memo)
    }

    private fun assertRelationIssues(issues: List<RestoreIssue>) {
        assertReasons(
            issues = issues,
            expected =
                listOf(
                    "orphan tracking for missing work 999" to 1,
                    "invalid tracking service 0" to 1,
                    "invalid tracking last chapter read" to 1,
                    "negative tracking total chapters" to 1,
                    "invalid tracking score" to 1,
                    "duplicate tracking service" to 1,
                    "orphan highlight for missing work 999" to 1,
                    "orphan highlight for missing chapter 999" to 1,
                    "highlight chapter belongs to another work" to 1,
                    "invalid highlight offsets" to 2,
                    "empty highlight text" to 1,
                    "duplicate highlight" to 1,
                    "orphan merged member for missing merge work 999" to 1,
                    "orphan merged member for missing member work 999" to 1,
                    "self merged member" to 1,
                    "duplicate merged member" to 1,
                    "orphan search metadata for missing work 999" to 1,
                    "duplicate search metadata" to 1,
                ),
        )
        assertTrue(
            issues.any { issue ->
                issue.location == "work 1:/w1 track 4" && issue.reason == "invalid tracking score"
            },
        )
        assertTrue(
            issues.any { issue ->
                issue.location == "search_metadata 999" &&
                    issue.reason == "orphan search metadata for missing work 999"
            },
        )
    }

    private fun assertRelationSnapshot(
        snapshot: LibraryState,
        searchMetadataCount: Int?,
    ) {
        val work1 = snapshot.works.single { record -> record.work.key == WorkKey(1L, "/w1") }
        val work2 = snapshot.works.single { record -> record.work.key == WorkKey(1L, "/w2") }

        assertEquals(1, work1.tracking.size)
        assertEquals(1, work1.tracking.single().syncId)
        assertEquals(0L, work1.tracking.single().libraryId)
        assertEquals(1, work1.highlights.size)
        assertEquals(0, work1.highlights.single().start)
        assertEquals(5, work1.highlights.single().end)
        assertEquals(1, work1.mergedMembers.size)
        assertEquals(WorkKey(1L, "/w2"), work1.mergedMembers.single().memberKey)
        assertEquals(1, searchMetadataCount)
        assertTrue(work2.tracking.isEmpty())
        assertTrue(work2.highlights.isEmpty())
        assertTrue(work2.mergedMembers.isEmpty())
    }

    private fun assertReasons(
        issues: List<RestoreIssue>,
        expected: List<Pair<String, Int>>,
    ) {
        val actual = issues.groupingBy { issue -> issue.reason }.eachCount()
        val required = expected.toMap()

        for ((reason, count) in required) {
            assertEquals(count, actual[reason], "Unexpected count for reason: $reason")
        }

        assertEquals(required.values.sum(), issues.size)
    }
}
