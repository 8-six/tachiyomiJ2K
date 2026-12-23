package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRepositoryTest {
    private val key = WorkKey(sourceId = 5L, path = "/work")

    @Test
    fun `an empty library has no favorite works`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(database = TachiDatabase(driver), ioDispatcher = dispatcher)

                assertFalse(library.hasFavoriteWorks())
            }
        }

    @Test
    fun `a library with only non favorite works has no favorite works`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(WorkSeed(isFavorite = false))
                val library = LibraryRepository(database = database, ioDispatcher = dispatcher)

                assertFalse(library.hasFavoriteWorks())
            }
        }

    @Test
    fun `a library with a favorite work has favorite works`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(WorkSeed(isFavorite = true))
                val library = LibraryRepository(database = database, ioDispatcher = dispatcher)

                assertTrue(library.hasFavoriteWorks())
            }
        }

    @Test
    fun `read times give each chapter in the history, leaving out ones never read`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries

                queries.insertWorkRow(WorkSeed(sourceId = 5L, path = "/work", title = "Work"))
                val workId = queries.workByKey(source_id = 5L, path = "/work").executeAsOne().id

                queries.insertHistory(work_id = workId, chapter_path = "/c1", last_read = 100L, read_duration = 0L)
                queries.insertHistory(work_id = workId, chapter_path = "/c2", last_read = 0L, read_duration = 0L)

                assertEquals(mapOf("/c1" to 100L), LibraryRepository(database, dispatcher).readTimes(key))
            }
        }

    @Test
    fun `update work metadata persists v4 fields and genres atomically`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(
                    WorkSeed(sourceId = 5L, path = "/work", title = "Work", author = "Old author"),
                )
                val library = LibraryRepository(database, dispatcher)
                val editing = LibraryEditingRepository(database, dispatcher)
                val initial = checkNotNull(library.getWorkMetadata(key))
                val metadata =
                    initial.copy(
                        author = "Author",
                        artist = "Artist",
                        description = "Description",
                        status = 2,
                        thumbnailUrl = "https://example.test/work",
                        dateAdded = 100L,
                        chapterFlags = 3,
                        viewerFlags = 4,
                        genres = listOf("Action", "Drama"),
                        lastUpdate = 1234L,
                        isInitialized = true,
                        isTitleHidden = true,
                        filteredScanlators = "group-a,group-b",
                        scanlatorPriority = "group-a|group-b",
                        smartMergeMode = 2,
                        preferredTracker = 1,
                        updateStrategy = 3,
                        memo = """{"note":"kept"}""",
                        isContentTypeLocked = true,
                    )

                val isUpdated = editing.updateWorkMetadata(key = key, metadata = metadata)
                val stored = library.getWorkMetadata(key)
                val isLockedCleared = editing.setContentTypeLocked(key = key, locked = false)
                val unlocked = library.getWorkMetadata(key)
                val isMissingUpdated =
                    editing.updateWorkMetadata(
                        key = WorkKey(sourceId = 9L, path = "/missing"),
                        metadata = metadata,
                    )

                assertTrue(isUpdated)
                assertEquals(metadata, stored)
                assertEquals(listOf("Action", "Drama"), database.libraryQueries.genresByWork(1L).executeAsList())
                assertTrue(isLockedCleared)
                assertEquals(false, unlocked?.isContentTypeLocked)
                assertFalse(isMissingUpdated)
                assertNull(library.getWorkMetadata(WorkKey(sourceId = 9L, path = "/missing")))
            }
        }

    @Test
    fun `viewer flags are stored per work and a missing work is reported`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val key = WorkKey(sourceId = 5L, path = "/work")

                database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 5L, path = "/work", title = "Work"))
                val library = LibraryRepository(database, dispatcher)
                val editing = LibraryEditingRepository(database, dispatcher)

                val isStored = editing.chapterSettings.setViewerFlags(key = key, flags = 0x14)
                val isMissingStored =
                    editing.chapterSettings.setViewerFlags(key = WorkKey(sourceId = 9L, path = "/missing"), flags = 1)

                assertTrue(isStored)
                assertEquals(0x14, library.getWorkMetadata(key)?.viewerFlags)
                assertFalse(isMissingStored)
            }
        }

    @Test
    fun `snapshot roundtrip preserves v4 columns highlights and merged members`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val mergeKey = WorkKey(sourceId = 1L, path = "/merge")
            val memberKey = WorkKey(sourceId = 2L, path = "/member")
            val categoryKey = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
            val snapshot = createV4Snapshot(dispatcher = dispatcher, mergeKey = mergeKey, memberKey = memberKey)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val summary = library.restore(snapshot)
                val restored = library.fullSnapshot()

                assertV4SnapshotRestored(
                    snapshot = snapshot,
                    restored = restored,
                    summary = summary,
                    mergeKey = mergeKey,
                    categoryKey = categoryKey,
                )
            }
        }

    @Test
    fun `fresh v4 schema has indexes and cascade deletes highlight and merged member`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val mergeKey = WorkKey(sourceId = 1L, path = "/merge")
            val memberKey = WorkKey(sourceId = 2L, path = "/member")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                driver.execute(null, "PRAGMA foreign_keys = ON", 0)
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val indexes = indexNames(driver)

                val mergeId = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/merge"))

                queries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/member"))
                ChapterRepository(database, dispatcher).saveChapter(
                    key = mergeKey,
                    chapter = ChapterRecord(path = "/ch1", title = "Chapter 1"),
                )
                HighlightRepository(database, dispatcher).addHighlight(
                    HighlightRecord(
                        workKey = mergeKey,
                        chapterPath = "/ch1",
                        start = 0,
                        end = 3,
                        text = "abc",
                    ),
                )
                MergeRepository(database, dispatcher).saveMember(
                    mergeKey = mergeKey,
                    member = MergedMemberRecord(memberKey = memberKey),
                )

                driver.execute(
                    identifier = null,
                    sql = "DELETE FROM work WHERE id = ?",
                    parameters = 1,
                    binders = { bindLong(0, mergeId) },
                )
                val highlightCount = countRows(driver, "highlight")
                val mergedMemberCount = countRows(driver, "merged_member")
                val chapterCount = countRows(driver, "chapter")

                assertTrue(
                    indexes.containsAll(
                        setOf(
                            "merged_member_work_id",
                            "highlight_work_id",
                            "highlight_chapter_path",
                            "search_metadata_uploader",
                            "search_metadata_indexed_extra",
                            "history_last_read",
                            "tracking_work_id",
                        ),
                    ),
                )
                assertTrue(indexSql(driver, "history_last_read").contains("DESC"))
                assertEquals(0L, highlightCount)
                assertEquals(0L, mergedMemberCount)
                assertEquals(0L, chapterCount)
            }
        }

    @Test
    fun `deleting a chapter cascades highlights through the composite foreign key`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val workKey = WorkKey(sourceId = 1L, path = "/work")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                driver.execute(null, "PRAGMA foreign_keys = ON", 0)
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val workId = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/work"))

                ChapterRepository(database, dispatcher).saveChapter(
                    key = workKey,
                    chapter = ChapterRecord(path = "/ch1", title = "Chapter 1"),
                )
                HighlightRepository(database, dispatcher).addHighlight(
                    HighlightRecord(
                        workKey = workKey,
                        chapterPath = "/ch1",
                        start = 0,
                        end = 3,
                        text = "abc",
                    ),
                )

                driver.execute(
                    identifier = null,
                    sql = "DELETE FROM chapter WHERE work_id = ? AND path = ?",
                    parameters = 2,
                    binders = {
                        bindLong(0, workId)
                        bindString(1, "/ch1")
                    },
                )

                assertEquals(0L, countRows(driver, "highlight"))
                assertEquals(0L, countRows(driver, "chapter"))
                assertEquals(1L, countRows(driver, "work"))
                assertTrue(HighlightRepository(database, dispatcher).getHighlights(workKey).isEmpty())
            }
        }

    private fun normalizeIds(state: LibraryState): LibraryState =
        state.copy(
            works =
                state.works.map { record ->
                    record.copy(
                        highlights =
                            record.highlights.map { highlight ->
                                highlight.copy(id = null)
                            },
                        mergedMembers =
                            record.mergedMembers.map { member ->
                                member.copy(id = null)
                            },
                    )
                },
        )

    private fun indexNames(driver: JdbcSqliteDriver): Set<String> {
        val result =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT name FROM sqlite_master WHERE type = 'index' AND name NOT LIKE 'sqlite_%'",
                mapper = { cursor ->
                    val names = mutableSetOf<String>()

                    while (cursor.next().value) {
                        cursor.getString(0)?.let(names::add)
                    }

                    QueryResult.Value(names)
                },
                parameters = 0,
            )

        return result.value
    }

    private fun indexSql(
        driver: JdbcSqliteDriver,
        index: String,
    ): String {
        val result =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT sql FROM sqlite_master WHERE type = 'index' AND name = ?",
                mapper = { cursor ->
                    QueryResult.Value(if (cursor.next().value) cursor.getString(0).orEmpty() else "")
                },
                parameters = 1,
                binders = { bindString(0, index) },
            )

        return result.value
    }

    private fun countRows(
        driver: JdbcSqliteDriver,
        table: String,
    ): Long {
        val result =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT COUNT(*) FROM $table",
                mapper = { cursor ->
                    cursor.next().value

                    QueryResult.Value(cursor.getLong(0) ?: 0L)
                },
                parameters = 0,
            )

        return result.value
    }

    private suspend fun createV4Snapshot(
        dispatcher: CoroutineDispatcher,
        mergeKey: WorkKey,
        memberKey: WorkKey,
    ): LibraryState =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)

            seedV4Metadata(database = database, dispatcher = dispatcher, mergeKey = mergeKey)
            seedV4ChapterDetails(
                database = database,
                dispatcher = dispatcher,
                mergeKey = mergeKey,
                memberKey = memberKey,
            )
            LibraryRepository(database, dispatcher).fullSnapshot()
        }

    private suspend fun seedV4Metadata(
        database: TachiDatabase,
        dispatcher: CoroutineDispatcher,
        mergeKey: WorkKey,
    ) {
        val queries = database.libraryQueries
        val mergeId = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/merge", title = "Merge"))

        queries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/member", title = "Member"))
        queries.insertCategoryRecord(
            name = "Parent",
            kind = "MANGA",
            sort_order = 0,
            flags = 0,
            manga_sort = null,
            parent_name = null,
            tracker_status = 0,
            update_interval = 0,
            update_last_run = 0L,
            date_added = 0L,
            date_modified = 0L,
        )
        queries.insertCategoryRecord(
            name = "Reading",
            kind = "MANGA",
            sort_order = 2,
            flags = 3,
            manga_sort = "a",
            parent_name = "Parent",
            tracker_status = 4,
            update_interval = 5,
            update_last_run = 600L,
            date_added = 100L,
            date_modified = 200L,
        )
        val categoryId = queries.categoryByNameKind(name = "Reading", kind = "MANGA").executeAsOne().id

        queries.insertWorkCategory(work_id = mergeId, category_id = categoryId)
        LibraryEditingRepository(database, dispatcher).updateWorkMetadata(mergeKey, v4Metadata())
    }

    private fun v4Metadata(): WorkMetadata =
        WorkMetadata(
            author = "Author",
            artist = "Artist",
            description = "Description",
            genres = listOf("Action"),
            status = 2,
            thumbnailUrl = "https://example.test/merge",
            dateAdded = 100L,
            chapterFlags = 3,
            viewerFlags = 4,
            lastUpdate = 1234L,
            isInitialized = true,
            isTitleHidden = true,
            filteredScanlators = "scan-a",
            scanlatorPriority = "scan-a|scan-b",
            smartMergeMode = 2,
            preferredTracker = 1,
            updateStrategy = 3,
            memo = """{"memo":1}""",
            isContentTypeLocked = true,
        )

    private suspend fun seedV4ChapterDetails(
        database: TachiDatabase,
        dispatcher: CoroutineDispatcher,
        mergeKey: WorkKey,
        memberKey: WorkKey,
    ) {
        ChapterRepository(database, dispatcher).saveChapter(
            key = mergeKey,
            chapter =
                ChapterRecord(
                    path = "/ch1",
                    title = "Chapter 1",
                    sourceOrder = 2L,
                    position = 7L,
                    isRead = true,
                    isBookmarked = true,
                    scanlator = "Scan",
                    bookmarkColor = 5,
                    isBlacklisted = true,
                    dateFetch = 300L,
                    dateUpload = 400L,
                    pagesLeft = 3L,
                    chapterNumber = 12.5,
                    memo = """{"chapter":1}""",
                ),
        )
        val highlightId =
            checkNotNull(
                HighlightRepository(database, dispatcher).addHighlight(
                    HighlightRecord(
                        workKey = mergeKey,
                        chapterPath = "/ch1",
                        start = 1,
                        end = 5,
                        text = "passage",
                        color = 2,
                        note = "note",
                        dateCreated = 500L,
                    ),
                ),
            )

        MergeRepository(database, dispatcher).saveMember(
            mergeKey = mergeKey,
            member =
                MergedMemberRecord(
                    memberKey = memberKey,
                    priority = 1,
                    isInfo = true,
                    getChapterUpdates = false,
                ),
        )

        assertTrue(highlightId > 0L)
    }

    private fun assertV4SnapshotRestored(
        snapshot: LibraryState,
        restored: LibraryState,
        summary: RestoreSummary,
        mergeKey: WorkKey,
        categoryKey: CategoryKey,
    ) {
        assertEquals(0, summary.ignored.size)
        assertEquals(normalizeIds(snapshot), normalizeIds(restored))
        val category = restored.categories.single { it.name == categoryKey.name }

        assertEquals(categoryKey, CategoryKey(kind = category.kind, name = category.name))
        assertEquals(600L, category.updateLastRun)
        assertEquals(2, category.order)
        assertEquals("Parent", category.parentName)
        val work = restored.works.first { record -> record.work.key == mergeKey }

        assertEquals(listOf("Action"), work.metadata.genres)
        assertEquals("Scan", work.chapterDetails.single().scanlator)
        assertEquals("passage", work.highlights.single().text)
        assertEquals(1, work.mergedMembers.single().priority)
    }
}
