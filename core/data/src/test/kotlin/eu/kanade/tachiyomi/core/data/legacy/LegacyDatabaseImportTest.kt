package eu.kanade.tachiyomi.core.data.legacy

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.SearchMetadataRecord
import eu.kanade.tachiyomi.core.data.SearchMetadataRepository
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass") // Full v29/v30 mapping and idempotency assertions share one fixture.
class LegacyDatabaseImportTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `v30 import maps every supported table and reruns idempotently without touching legacy file`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 30).use { fixture -> seedV30(fixture) }
            val bytesBefore = Files.readAllBytes(legacyFile)
            val hashBefore = sha256(legacyFile)
            val entriesBefore = directoryEntries(directory)
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)

                assertEquals(
                    LegacyImportCheck.Available(version = 30, works = 3, categories = 4),
                    legacy.check(),
                )
                val first = legacy.importLibrary() as LegacyImportResult.Imported
                val firstSnapshot = library.fullSnapshot()
                val second = legacy.importLibrary() as LegacyImportResult.Imported
                val secondSnapshot = library.fullSnapshot()

                val names = library.categoryIds().entries.associate { (key, id) -> id to key.name }

                assertEquals(
                    mapOf(10L to "Reading", 11L to "Fantasy", 12L to "Novels", 13L to "Novel Child"),
                    first.report.categoryIds?.mapValues { (_, id) -> names[id] },
                )
                assertNull(second.report.categoryIds, "by then the settings already name the new numbers")
                assertV30Report(first.report)
                assertSecondV30Report(second.report)
                assertEquals(firstSnapshot, secondSnapshot)
                assertV30Categories(firstSnapshot)
                assertV30Manga(firstSnapshot)
                assertV30Novel(firstSnapshot)
                assertV30SearchMetadata(database = database, dispatcher = dispatcher)
            }

            assertEquals(bytesBefore.toList(), Files.readAllBytes(legacyFile).toList())
            assertEquals(hashBefore, sha256(legacyFile))
            assertEquals(entriesBefore, directoryEntries(directory))
        }

    @Test
    fun `v29 import defaults manga kind and handles categories chapters history and tracking`() =
        runTest {
            val legacyFile = directory.resolve("tachiyomi.db")

            LegacyDatabaseFixture.create(file = legacyFile, version = 29).use { fixture -> seedV29(fixture) }
            val bytesBefore = Files.readAllBytes(legacyFile)
            val hashBefore = sha256(legacyFile)
            val entriesBefore = directoryEntries(directory)
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val legacy = legacyImport(file = legacyFile, database = database, dispatcher = dispatcher)

                assertEquals(
                    LegacyImportCheck.Available(version = 29, works = 1, categories = 2),
                    legacy.check(),
                )
                val result = legacy.importLibrary() as LegacyImportResult.Imported
                val report = result.report
                val snapshot = library.fullSnapshot()

                assertEquals(29, report.version)
                assertEquals(1, report.works)
                assertEquals(2, report.categories)
                assertEquals(1, report.chapters)
                assertEquals(1, report.history)
                assertEquals(1, report.tracks)
                assertEquals(0, report.highlights)
                assertEquals(0, report.mergedMembers)
                assertEquals(0, report.searchMetadata)
                assertEquals(0, report.omittedPluginStorageEntries)
                assertEquals(emptyList<Any>(), report.ignored)
                assertEquals(listOf(LegacyImportLimitation.CUSTOM_INFO_AND_COVERS), report.limitations)
                assertV29Snapshot(snapshot)
            }

            assertEquals(bytesBefore.toList(), Files.readAllBytes(legacyFile).toList())
            assertEquals(hashBefore, sha256(legacyFile))
            assertEquals(entriesBefore, directoryEntries(directory))
        }

    private fun seedV30(fixture: LegacyDatabaseFixture) {
        seedV30Categories(fixture)
        seedV30Works(fixture)
        seedV30Chapters(fixture)
        seedV30Relations(fixture)
        seedV30HighlightsAndMerge(fixture)
    }

    private fun seedV30Categories(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "categories",
            "_id" to 10L,
            "name" to "Reading",
            "sort" to 1,
            "flags" to 2,
            "manga_order" to "t",
            "parent_id" to 0L,
            "tracker_status" to 3,
            "update_interval" to 4,
            "update_last_run" to 5,
            "date_added" to 6L,
            "date_modified" to 7L,
            "content_type" to 0,
        )
        fixture.insert(
            "categories",
            "_id" to 11L,
            "name" to "Fantasy",
            "sort" to 2,
            "manga_order" to "",
            "parent_id" to 10L,
            "date_added" to 0L,
            "date_modified" to 0L,
            "content_type" to 0,
        )
        fixture.insert(
            "categories",
            "_id" to 12L,
            "name" to "Novels",
            "sort" to 3,
            "manga_order" to "n",
            "content_type" to 1,
        )
        fixture.insert(
            "categories",
            "_id" to 13L,
            "name" to "Novel Child",
            "sort" to 4,
            "manga_order" to "",
            "parent_id" to 12L,
            "content_type" to 1,
        )
    }

    private fun seedV30Works(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "mangas",
            "_id" to 100L,
            "source" to 1L,
            "url" to "/manga/one",
            "artist" to "Artist A",
            "author" to "Author A",
            "description" to "Desc A",
            "genre" to "Action, Sci-Fi , , Drama",
            "title" to "Manga One",
            "status" to 2,
            "thumbnail_url" to "https://thumb",
            "favorite" to 1,
            "last_update" to 1000L,
            "initialized" to 1,
            "viewer" to 3,
            "hideTitle" to 1,
            "chapter_flags" to 5,
            "date_added" to 2000L,
            "filtered_scanlators" to "bad1,bad2",
            "scanlator_priority" to """["s1"]""",
            "smart_merge_mode" to 2,
            "preferred_tracker" to 1,
            "update_strategy" to 1,
            "memo" to """{"private":true}""",
            "content_type" to 0,
            "content_type_locked" to 1,
        )
        fixture.insert(
            "mangas",
            "_id" to 200L,
            "source" to 2L,
            "url" to "/novel/one",
            "title" to "Novel One",
            "favorite" to 1,
            "content_type" to 1,
            "content_type_locked" to 0,
        )
        fixture.insert(
            "mangas",
            "_id" to 300L,
            "source" to 4L,
            "url" to "/manga/member",
            "title" to "Member",
            "content_type" to 0,
        )
    }

    private fun seedV30Chapters(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "chapters",
            "_id" to 1000L,
            "manga_id" to 100L,
            "url" to "/chapter/1",
            "name" to "Chapter 1",
            "scanlator" to "Scans",
            "read" to 1,
            "bookmark" to 1,
            "last_page_read" to 42,
            "pages_left" to 3,
            "chapter_number" to 1.5,
            "source_order" to 10L,
            "date_fetch" to 3000L,
            "date_upload" to 4000L,
            "memo" to """{"key":"value"}""",
            "bookmark_color" to 4,
            "blacklisted" to 1,
        )
        fixture.insert(
            "chapters",
            "_id" to 1001L,
            "manga_id" to 200L,
            "url" to "/chapter/n1",
            "name" to "Novel Chapter 1",
            "scanlator" to null,
            "read" to 0,
            "bookmark" to 0,
            "last_page_read" to 123,
            "pages_left" to 2,
            "chapter_number" to -1.0,
            "source_order" to 5L,
            "date_fetch" to 3100L,
            "date_upload" to 4100L,
            "memo" to "not-json",
            "bookmark_color" to 0,
            "blacklisted" to 0,
        )
    }

    private fun seedV30Relations(fixture: LegacyDatabaseFixture) {
        fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 100L, "category_id" to 10L)
        fixture.insert("mangas_categories", "_id" to 2L, "manga_id" to 100L, "category_id" to 11L)
        fixture.insert("mangas_categories", "_id" to 3L, "manga_id" to 200L, "category_id" to 12L)
        fixture.insert("mangas_categories", "_id" to 4L, "manga_id" to 200L, "category_id" to 13L)
        fixture.insert(
            "history",
            "history_id" to 1L,
            "history_chapter_id" to 1000L,
            "history_last_read" to 5000L,
            "history_time_read" to 6000L,
        )
        fixture.insert(
            "history",
            "history_id" to 2L,
            "history_chapter_id" to 1001L,
            "history_last_read" to null,
            "history_time_read" to null,
        )
        fixture.insert(
            "manga_sync",
            "_id" to 1L,
            "manga_id" to 100L,
            "sync_id" to 1,
            "remote_id" to 777L,
            "library_id" to 888L,
            "title" to "Track Manga",
            "last_chapter_read" to 12.5,
            "total_chapters" to 50,
            "status" to 2,
            "score" to 8.5,
            "remote_url" to "https://track/manga",
            "start_date" to 7000L,
            "finish_date" to 8000L,
            "private" to 1,
        )
        fixture.insert(
            "manga_sync",
            "_id" to 2L,
            "manga_id" to 200L,
            "sync_id" to 2,
            "remote_id" to 778L,
            "library_id" to null,
            "title" to "Track Novel",
            "last_chapter_read" to 3.0,
            "total_chapters" to 10,
            "status" to 1,
            "score" to 7.5,
            "remote_url" to "https://track/novel",
            "start_date" to 7100L,
            "finish_date" to 8100L,
            "private" to 0,
        )
    }

    private fun seedV30HighlightsAndMerge(fixture: LegacyDatabaseFixture) {
        seedV30Highlights(fixture)
        seedV30MergeMetadataAndPluginStorage(fixture)
    }

    private fun seedV30Highlights(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "highlights",
            "_id" to 1L,
            "manga_id" to 100L,
            "chapter_id" to 1000L,
            "start_offset" to 5,
            "end_offset" to 12,
            "text" to "highlight",
            "color" to 3,
            "note" to "note",
            "date_created" to 9000L,
        )
        fixture.insert(
            "highlights",
            "_id" to 2L,
            "manga_id" to 200L,
            "chapter_id" to 1001L,
            "start_offset" to 0,
            "end_offset" to 4,
            "text" to "novel quote",
            "color" to 1,
            "note" to null,
            "date_created" to 9100L,
        )
    }

    private fun seedV30MergeMetadataAndPluginStorage(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "merged_manga",
            "_id" to 1L,
            "merge_id" to 100L,
            "manga_id" to 300L,
            "priority" to 2,
            "is_info_manga" to 1,
            "get_chapter_updates" to 0,
        )
        fixture.createSearchMetadata()
        fixture.insert(
            "search_metadata",
            "manga_id" to 100L,
            "uploader" to "uploader",
            "extra" to """{"a":1}""",
            "indexed_extra" to "indexed",
            "extra_version" to 2,
        )
        fixture.insert(
            "search_metadata",
            "manga_id" to 200L,
            "uploader" to null,
            "extra" to "{}",
            "indexed_extra" to null,
            "extra_version" to 0,
        )
        fixture.insert(
            "novel_plugin_storage",
            "plugin_id" to "ln-a",
            "key" to "k1",
            "value" to "{}",
            "expires" to 0L,
        )
        fixture.insert(
            "novel_plugin_storage",
            "plugin_id" to "ln-b",
            "key" to "k2",
            "value" to "[]",
            "expires" to 123L,
        )
        fixture.createUnknownTable(name = "legacy_extra", rows = listOf("a", "b"))
    }

    private fun seedV29(fixture: LegacyDatabaseFixture) {
        seedV29CatalogAndMangas(fixture)
        seedV29ChaptersAndTracking(fixture)
    }

    private fun seedV29CatalogAndMangas(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "categories",
            "_id" to 1L,
            "name" to "Manga Cat",
            "sort" to 10,
            "flags" to 1,
            "manga_order" to "a",
            "tracker_status" to 2,
            "update_interval" to 3,
            "update_last_run" to 4L,
            "date_added" to 5L,
            "date_modified" to 6L,
        )
        fixture.insert(
            "categories",
            "_id" to 2L,
            "name" to "Child",
            "sort" to 2,
            "parent_id" to 1L,
        )
        fixture.insert(
            "mangas",
            "_id" to 10L,
            "source" to 5L,
            "url" to "/v29/manga",
            "genre" to "A, B",
            "title" to "Legacy 29",
            "status" to 1,
            "favorite" to 1,
            "initialized" to 1,
            "viewer" to 2,
            "hideTitle" to 1,
            "chapter_flags" to 3,
        )
    }

    private fun seedV29ChaptersAndTracking(fixture: LegacyDatabaseFixture) {
        fixture.insert(
            "chapters",
            "_id" to 100L,
            "manga_id" to 10L,
            "url" to "/v29/ch1",
            "name" to "Ch 1",
            "last_page_read" to 9,
            "chapter_number" to 2.0,
            "source_order" to 1L,
        )
        fixture.insert("mangas_categories", "_id" to 1L, "manga_id" to 10L, "category_id" to 1L)
        fixture.insert(
            "history",
            "history_id" to 1L,
            "history_chapter_id" to 100L,
            "history_last_read" to 100L,
            "history_time_read" to 200L,
        )
        fixture.insert(
            "manga_sync",
            "_id" to 1L,
            "manga_id" to 10L,
            "sync_id" to 1,
            "remote_id" to 55L,
            "library_id" to null,
            "title" to "Track",
            "last_chapter_read" to 9.0,
            "total_chapters" to 10,
            "status" to 1,
        )
    }

    private fun assertV30Report(report: LegacyImportReport) {
        assertEquals(30, report.version)
        assertEquals(3, report.works)
        assertEquals(4, report.categories)
        assertEquals(2, report.chapters)
        assertEquals(2, report.history)
        assertEquals(2, report.tracks)
        assertEquals(2, report.highlights)
        assertEquals(1, report.mergedMembers)
        assertEquals(2, report.searchMetadata)
        assertEquals(2, report.omittedPluginStorageEntries)
        assertEquals(
            listOf(LegacyImportLimitation.CUSTOM_INFO_AND_COVERS, LegacyImportLimitation.NOVEL_PLUGIN_STORAGE),
            report.limitations,
        )
        assertEquals(2, report.ignored.size)
        val reasons = report.ignored.map { issue -> issue.reason }

        assertTrue(reasons.any { reason -> reason.contains("novel plugin storage") })
        assertTrue(reasons.any { reason -> reason.contains("unsupported legacy table") })
    }

    private fun assertSecondV30Report(report: LegacyImportReport) {
        assertEquals(30, report.version)
        assertEquals(0, report.works)
        assertEquals(0, report.categories)
        assertEquals(0, report.chapters)
        assertEquals(0, report.history)
        assertEquals(0, report.tracks)
        assertEquals(0, report.highlights)
        assertEquals(0, report.mergedMembers)
        assertEquals(0, report.searchMetadata)
        assertEquals(2, report.omittedPluginStorageEntries)
        assertEquals(
            listOf(LegacyImportLimitation.CUSTOM_INFO_AND_COVERS, LegacyImportLimitation.NOVEL_PLUGIN_STORAGE),
            report.limitations,
        )
        val reasons = report.ignored.map { issue -> issue.reason }

        assertEquals(9, report.ignored.size)
        assertEquals(3, reasons.count { reason -> reason == "existing work already exists" })
        assertEquals(4, reasons.count { reason -> reason == "existing category already exists" })
        assertTrue(reasons.any { reason -> reason.contains("novel plugin storage") })
        assertTrue(reasons.any { reason -> reason.contains("unsupported legacy table") })
    }

    private fun assertV30Categories(snapshot: LibraryState) {
        val byKey = snapshot.categories.associateBy { category -> CategoryKey(category.kind, category.name) }
        val reading = byKey.getValue(CategoryKey(MediaKind.MANGA, "Reading"))
        val fantasy = byKey.getValue(CategoryKey(MediaKind.MANGA, "Fantasy"))
        val novels = byKey.getValue(CategoryKey(MediaKind.NOVEL, "Novels"))
        val novelChild = byKey.getValue(CategoryKey(MediaKind.NOVEL, "Novel Child"))

        assertEquals(4, snapshot.categories.size)
        assertEquals(1, reading.order)
        assertEquals(2, reading.flags)
        assertEquals('t', reading.mangaSort)
        assertNull(reading.parentName)
        assertEquals(3, reading.trackerStatus)
        assertEquals(4, reading.updateInterval)
        assertEquals(5L, reading.updateLastRun)
        assertEquals(6L, reading.dateAdded)
        assertEquals(7L, reading.dateModified)
        assertEquals('a', fantasy.mangaSort)
        assertEquals("Reading", fantasy.parentName)
        assertEquals('n', novels.mangaSort)
        assertNull(novels.parentName)
        assertEquals("Novels", novelChild.parentName)
        assertEquals('a', novelChild.mangaSort)
    }

    private fun assertV30Manga(snapshot: LibraryState) {
        val key = WorkKey(sourceId = 1L, path = "/manga/one")
        val record = snapshot.works.single { work -> work.work.key == key }

        assertV30MangaMetadata(record)
        assertV30MangaContent(record)
        assertV30MangaRelations(record)
    }

    private fun assertV30MangaMetadata(record: WorkRecord) {
        val metadata = record.metadata

        assertEquals("Manga One", record.work.title)
        assertEquals(MediaKind.MANGA, record.work.kind)
        assertTrue(record.work.isFavorite)
        assertEquals("Author A", metadata.author)
        assertEquals("Artist A", metadata.artist)
        assertEquals("Desc A", metadata.description)
        assertEquals(listOf("Action", "Sci-Fi", "Drama"), metadata.genres)
        assertEquals(2, metadata.status)
        assertEquals("https://thumb", metadata.thumbnailUrl)
        assertEquals(2000L, metadata.dateAdded)
        assertEquals(5, metadata.chapterFlags)
        assertEquals(3, metadata.viewerFlags)
        assertEquals(1000L, metadata.lastUpdate)
        assertTrue(metadata.isInitialized)
        assertTrue(metadata.isTitleHidden)
        assertEquals("bad1,bad2", metadata.filteredScanlators)
        assertEquals("""["s1"]""", metadata.scanlatorPriority)
        assertEquals(2, metadata.smartMergeMode)
        assertEquals(1, metadata.preferredTracker)
        assertEquals(1, metadata.updateStrategy)
        assertEquals("""{"private":true}""", metadata.memo)
        assertTrue(metadata.isContentTypeLocked)
        assertEquals(
            setOf(CategoryKey(MediaKind.MANGA, "Reading"), CategoryKey(MediaKind.MANGA, "Fantasy")),
            record.categoryKeys.toSet(),
        )
    }

    private fun assertV30MangaContent(record: WorkRecord) {
        val chapter = record.chapters.single()
        val detail = record.chapterDetails.single()

        assertEquals(
            Chapter(
                path = "/chapter/1",
                title = "Chapter 1",
                sourceOrder = 10L,
                position = ReadingPosition.Page(42L),
                isRead = true,
                isBookmarked = true,
                scanlator = "Scans",
                chapterNumber = 1.5,
                isBlacklisted = true,
                bookmarkColor = 4,
                dateUpload = 4000L,
            ),
            chapter,
        )
        assertEquals(
            ChapterRecord(
                path = "/chapter/1",
                title = "Chapter 1",
                sourceOrder = 10L,
                position = 42L,
                isRead = true,
                isBookmarked = true,
                scanlator = "Scans",
                bookmarkColor = 4,
                isBlacklisted = true,
                dateFetch = 3000L,
                dateUpload = 4000L,
                pagesLeft = 3L,
                chapterNumber = 1.5,
                memo = """{"key":"value"}""",
            ),
            detail,
        )
    }

    private fun assertV30MangaRelations(record: WorkRecord) {
        val tracking = record.tracking.single()
        val highlight = record.highlights.single()
        val member = record.mergedMembers.single()

        assertEquals(listOf(HistoryRecord("/chapter/1", lastRead = 5000L, readDuration = 6000L)), record.history)
        assertEquals(
            TrackingRecord(
                syncId = 1,
                libraryId = 888L,
                mediaId = 777L,
                trackingUrl = "https://track/manga",
                title = "Track Manga",
                lastChapterRead = 12.5f,
                totalChapters = 50,
                score = 8.5f,
                status = 2,
                startedReadingDate = 7000L,
                finishedReadingDate = 8000L,
                isPrivate = true,
            ),
            tracking,
        )
        assertEquals(
            HighlightRecord(
                id = 1L,
                workKey = record.work.key,
                chapterPath = "/chapter/1",
                start = 5,
                end = 12,
                text = "highlight",
                color = 3,
                note = "note",
                dateCreated = 9000L,
            ),
            highlight,
        )
        assertEquals(WorkKey(sourceId = 4L, path = "/manga/member"), member.memberKey)
        assertEquals(2, member.priority)
        assertTrue(member.isInfo)
        assertFalse(member.getChapterUpdates)
    }

    private fun assertV30Novel(snapshot: LibraryState) {
        val key = WorkKey(sourceId = 2L, path = "/novel/one")
        val record = snapshot.works.single { work -> work.work.key == key }
        val chapter = record.chapters.single()
        val detail = record.chapterDetails.single()
        val tracking = record.tracking.single()
        val highlight = record.highlights.single()

        assertEquals("Novel One", record.work.title)
        assertEquals(MediaKind.NOVEL, record.work.kind)
        assertTrue(record.work.isFavorite)
        assertNull(record.metadata.author)
        assertEquals(emptyList<String>(), record.metadata.genres)
        assertEquals("{}", record.metadata.memo)
        assertFalse(record.metadata.isContentTypeLocked)
        assertEquals(
            setOf(CategoryKey(MediaKind.NOVEL, "Novels"), CategoryKey(MediaKind.NOVEL, "Novel Child")),
            record.categoryKeys.toSet(),
        )
        assertEquals(ReadingPosition.Text(123L), chapter.position)
        assertFalse(chapter.isRead)
        assertNull(detail.chapterNumber)
        assertEquals("{}", detail.memo)
        assertEquals(null, detail.scanlator)
        assertEquals(2L, detail.pagesLeft)
        assertEquals(3100L, detail.dateFetch)
        assertEquals(4100L, detail.dateUpload)
        assertEquals(listOf(HistoryRecord("/chapter/n1", lastRead = 0L, readDuration = 0L)), record.history)
        assertEquals(0L, tracking.libraryId)
        assertEquals(778L, tracking.mediaId)
        assertEquals(3.0f, tracking.lastChapterRead)
        assertEquals(7.5f, tracking.score)
        assertFalse(tracking.isPrivate)
        assertEquals(
            HighlightRecord(
                id = 2L,
                workKey = record.work.key,
                chapterPath = "/chapter/n1",
                start = 0,
                end = 4,
                text = "novel quote",
                color = 1,
                note = null,
                dateCreated = 9100L,
            ),
            highlight,
        )
    }

    private suspend fun assertV30SearchMetadata(
        database: TachiDatabase,
        dispatcher: TestDispatcher,
    ) {
        val repository = SearchMetadataRepository(database, dispatcher)
        val manga = repository.getSearchMetadata(WorkKey(sourceId = 1L, path = "/manga/one"))
        val novel = repository.getSearchMetadata(WorkKey(sourceId = 2L, path = "/novel/one"))

        assertEquals(
            SearchMetadataRecord(
                workKey = WorkKey(sourceId = 1L, path = "/manga/one"),
                uploader = "uploader",
                extra = """{"a":1}""",
                indexedExtra = "indexed",
                extraVersion = 2,
            ),
            manga,
        )
        assertEquals(
            SearchMetadataRecord(
                workKey = WorkKey(sourceId = 2L, path = "/novel/one"),
                uploader = null,
                extra = "{}",
                indexedExtra = null,
                extraVersion = 0,
            ),
            novel,
        )
    }

    private fun assertV29Snapshot(snapshot: LibraryState) {
        val category = snapshot.categories.single { item -> item.name == "Child" }
        val record: WorkRecord = snapshot.works.single()
        val chapter = record.chapters.single()
        val tracking = record.tracking.single()

        assertEquals("Manga Cat", category.parentName)
        assertEquals(MediaKind.MANGA, record.work.kind)
        assertFalse(record.metadata.isContentTypeLocked)
        assertEquals(listOf("A", "B"), record.metadata.genres)
        assertEquals(setOf(CategoryKey(MediaKind.MANGA, "Manga Cat")), record.categoryKeys.toSet())
        assertEquals(ReadingPosition.Page(9L), chapter.position)
        assertEquals(2.0, record.chapterDetails.single().chapterNumber)
        assertEquals(0L, tracking.libraryId)
        assertEquals(55L, tracking.mediaId)
    }
}
