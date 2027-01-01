package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRestoreTest {
    private val mergeKey = WorkKey(sourceId = 1L, path = "/merge")
    private val memberKey = WorkKey(sourceId = 2L, path = "/member")

    @Test
    fun `restoring existing work keeps local metadata and applies backup favorite and flags`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries

                queries.insertWorkRow(
                    WorkSeed(sourceId = 1L, path = "/merge", title = "Old title", author = "Old author"),
                )
                LibraryEditingRepository(database, dispatcher).updateWorkMetadata(
                    key = mergeKey,
                    metadata = localV4Metadata(),
                )
                val library = LibraryRepository(database, dispatcher)
                val summary =
                    library.restore(
                        LibraryState(
                            works =
                                listOf(
                                    WorkRecord(
                                        work =
                                            Work(
                                                key = mergeKey,
                                                title = "Restored title",
                                                kind = MediaKind.MANGA,
                                                isFavorite = false,
                                            ),
                                        metadata = backupMetadata(),
                                    ),
                                ),
                        ),
                    )
                val work = queries.workByKey(source_id = 1L, path = "/merge").executeAsOne()
                val stored = checkNotNull(library.getWorkMetadata(mergeKey))

                assertEquals(0, summary.ignored.size)
                assertLocalMetadataPreserved(title = work.title, favorite = work.favorite, metadata = stored)
                assertBackupFieldsApplied(metadata = stored)
                assertLocalV4FieldsPreserved(stored)
            }
        }

    @Test
    fun `a work only seen while browsing takes what the backup knows of it`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val work = Work(key = mergeKey, title = "Merge", kind = MediaKind.MANGA, isFavorite = true)
                val backup = localV4Metadata()

                database.libraryQueries.insertWorkRow(WorkSeed(path = "/merge", isFavorite = false))
                library.restore(LibraryState(works = listOf(WorkRecord(work = work, metadata = backup))))

                val stored = checkNotNull(library.getWorkMetadata(mergeKey))

                assertEquals(backup.status, stored.status)
                assertEquals(backup.memo, stored.memo)
                assertEquals(backup.updateStrategy, stored.updateStrategy)
                assertEquals(backup.lastUpdate, stored.lastUpdate)
                assertTrue(stored.isInitialized)
            }
        }

    @Test
    fun `a backup without the date a work was added takes the one of its chapters`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)

                library.restore(undatedBackup())

                assertEquals(65_678, library.getWorkMetadata(mergeKey)?.dateAdded)
            }
        }

    @Test
    fun `a backup without the date a work was added keeps the one stored`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val workId = database.libraryQueries.insertWorkRow(WorkSeed(path = "/merge"))

                database.libraryQueries.updateWorkDateAdded(date_added = 1234, id = workId)
                library.restore(undatedBackup())

                assertEquals(1234, library.getWorkMetadata(mergeKey)?.dateAdded)
            }
        }

    @Test
    fun `a chapter takes the pages left of the side that read further, and the backup's memo when it has none`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val workId = database.libraryQueries.insertWorkRow(WorkSeed(path = "/merge"))
                val memo = """{"slug":"a"}"""

                database.libraryQueries.insertChapterRow(workId, ChapterSeed(path = "/ch1", title = "Chapter 1"))
                LibraryRepository(database, dispatcher).restore(
                    LibraryState(
                        works =
                            listOf(
                                WorkRecord(
                                    work =
                                        Work(
                                            key = mergeKey,
                                            title = "Merge",
                                            kind = MediaKind.MANGA,
                                            isFavorite = true,
                                        ),
                                    chapters =
                                        listOf(
                                            Chapter(
                                                path = "/ch1",
                                                title = "Chapter 1",
                                                sourceOrder = 1L,
                                                position = ReadingPosition.Page(12),
                                                isRead = false,
                                                isBookmarked = false,
                                            ),
                                        ),
                                    chapterDetails =
                                        listOf(
                                            ChapterRecord(
                                                path = "/ch1",
                                                title = "Chapter 1",
                                                position = 12L,
                                                pagesLeft = 8L,
                                                memo = memo,
                                            ),
                                        ),
                                ),
                            ),
                    ),
                )

                val stored = database.libraryQueries.chapterByKey(work_id = workId, path = "/ch1").executeAsOne()

                assertEquals(12L, stored.position)
                assertEquals(8L, stored.pages_left)
                assertEquals(memo, stored.memo)
            }
        }

    @Test
    fun `an existing unlocked novel keeps its kind when the backup is an unlocked manga`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries

                queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/merge", kind = MediaKind.NOVEL))
                val summary = LibraryRepository(database, dispatcher).restore(lockedTypeState(locked = false))
                val stored = queries.workByKey(source_id = 1L, path = "/merge").executeAsOne()

                assertEquals(1, summary.restoredWorks)
                assertEquals(0, summary.ignored.size)
                assertEquals(MediaKind.NOVEL.name, stored.kind)
                assertFalse(stored.content_type_locked)
            }
        }

    @Test
    fun `a locked manga backup changes an existing novel kind`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries

                queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/merge", kind = MediaKind.NOVEL))
                val summary = LibraryRepository(database, dispatcher).restore(lockedTypeState(locked = true))
                val stored = queries.workByKey(source_id = 1L, path = "/merge").executeAsOne()

                assertEquals(1, summary.restoredWorks)
                assertEquals(MediaKind.MANGA.name, stored.kind)
                assertTrue(stored.content_type_locked)
            }
        }

    @Test
    fun `a locked existing novel keeps its kind over a locked manga backup`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                val workId =
                    database.libraryQueries.insertWorkRow(
                        WorkSeed(sourceId = 1L, path = "/merge", kind = MediaKind.NOVEL),
                    )

                database.libraryQueries.updateWorkContentTypeLocked(content_type_locked = true, id = workId)
                val summary = LibraryRepository(database, dispatcher).restore(lockedTypeState(locked = true))
                val stored = database.libraryQueries.workByKey(source_id = 1L, path = "/merge").executeAsOne()

                assertEquals(1, summary.restoredWorks)
                assertEquals(MediaKind.NOVEL.name, stored.kind)
                assertTrue(stored.content_type_locked)
            }
        }

    @Test
    fun `self merged member is ignored and recorded`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/merge"))
                val state =
                    LibraryState(
                        works =
                            listOf(
                                WorkRecord(
                                    work =
                                        Work(
                                            key = mergeKey,
                                            title = "Merge",
                                            kind = MediaKind.MANGA,
                                            isFavorite = true,
                                        ),
                                    mergedMembers = listOf(MergedMemberRecord(memberKey = mergeKey)),
                                ),
                            ),
                    )
                val summary = LibraryRepository(database, dispatcher).restore(state)
                val issue = summary.ignored.single()

                assertEquals(1, summary.restoredWorks)
                assertTrue(issue.reason.contains("self merged member"))
                assertTrue(MergeRepository(database, dispatcher).getMembers(mergeKey).isEmpty())
            }
        }

    @Test
    fun `highlight with missing chapter is ignored and recorded`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val state =
                    LibraryState(
                        works =
                            listOf(
                                WorkRecord(
                                    work =
                                        Work(
                                            key = mergeKey,
                                            title = "Merge",
                                            kind = MediaKind.MANGA,
                                            isFavorite = true,
                                        ),
                                    highlights =
                                        listOf(
                                            HighlightRecord(
                                                workKey = mergeKey,
                                                chapterPath = "/missing",
                                                start = 0,
                                                end = 1,
                                                text = "text",
                                            ),
                                        ),
                                ),
                            ),
                    )
                val summary = LibraryRepository(database, dispatcher).restore(state)
                val issue = summary.ignored.single()

                assertEquals(1, summary.restoredWorks)
                assertTrue(issue.reason.contains("missing chapter /missing"))
                assertTrue(HighlightRepository(database, dispatcher).getHighlights(mergeKey).isEmpty())
            }
        }

    @Test
    fun `restoring existing work keeps manual category positions`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val categoryKey = CategoryKey(kind = MediaKind.MANGA, name = "Reading")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val workId = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/merge"))
                val categoryId = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)

                queries.attachCategory(workId = workId, categoryId = categoryId)
                CategoryRepository(database, dispatcher)
                    .rearrangeCategory(key = categoryKey, orderedWorkKeys = listOf(mergeKey))
                val library = LibraryRepository(database, dispatcher)
                val state =
                    LibraryState(
                        categories = listOf(CategoryRecord(name = "Reading", kind = MediaKind.MANGA)),
                        works =
                            listOf(
                                WorkRecord(
                                    work =
                                        Work(
                                            key = mergeKey,
                                            title = "Restored",
                                            kind = MediaKind.MANGA,
                                            isFavorite = true,
                                        ),
                                    categoryKeys = listOf(categoryKey),
                                ),
                            ),
                    )

                library.restore(state)
                val restored = library.fullSnapshot().works.single()

                assertEquals(listOf(categoryKey), restored.categoryKeys)
                assertEquals(mapOf(categoryKey to 0), restored.categoryPositions)
            }
        }

    @Test
    fun `restoring the same state twice is idempotent`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val categoryKey = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
            val state = idempotentState(categoryKey)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)

                library.restore(state)
                val firstSnapshot = library.fullSnapshot()
                val secondSummary = library.restore(state)
                val secondSnapshot = library.fullSnapshot()
                val restored = secondSnapshot.works.first { record -> record.work.key == mergeKey }

                assertEquals(0, secondSummary.ignored.size)
                assertEquals(firstSnapshot, secondSnapshot)
                assertEquals(1, secondSnapshot.categories.size)
                assertEquals(1, restored.chapters.size)
                assertEquals(listOf(categoryKey), restored.categoryKeys)
                assertEquals(1, restored.highlights.size)
                assertEquals(1, restored.mergedMembers.size)
            }
        }

    private fun undatedBackup(): LibraryState =
        LibraryState(
            works =
                listOf(
                    WorkRecord(
                        work = Work(key = mergeKey, title = "Merge", kind = MediaKind.MANGA, isFavorite = true),
                        chapters =
                            listOf(
                                Chapter(
                                    path = "/ch1",
                                    title = "Chapter 1",
                                    sourceOrder = 0,
                                    position = ReadingPosition.Page(0),
                                    isRead = false,
                                    isBookmarked = false,
                                ),
                            ),
                        chapterDetails = listOf(ChapterRecord(path = "/ch1", title = "Chapter 1", dateFetch = 5678)),
                    ),
                ),
        )

    private fun idempotentState(categoryKey: CategoryKey): LibraryState =
        LibraryState(
            categories = listOf(CategoryRecord(name = "Reading", kind = MediaKind.MANGA)),
            works =
                listOf(
                    WorkRecord(
                        work =
                            Work(
                                key = mergeKey,
                                title = "Merge",
                                kind = MediaKind.MANGA,
                                isFavorite = true,
                            ),
                        metadata = WorkMetadata(genres = listOf("Action")),
                        categoryKeys = listOf(categoryKey),
                        chapters =
                            listOf(
                                Chapter(
                                    path = "/ch1",
                                    title = "Chapter 1",
                                    sourceOrder = 1L,
                                    position = ReadingPosition.Page(0),
                                    isRead = false,
                                    isBookmarked = false,
                                ),
                            ),
                        chapterDetails = listOf(ChapterRecord(path = "/ch1", title = "Chapter 1")),
                        highlights =
                            listOf(
                                HighlightRecord(
                                    workKey = mergeKey,
                                    chapterPath = "/ch1",
                                    start = 0,
                                    end = 3,
                                    text = "abc",
                                ),
                            ),
                        mergedMembers = listOf(MergedMemberRecord(memberKey = memberKey)),
                    ),
                    WorkRecord(
                        work =
                            Work(
                                key = memberKey,
                                title = "Member",
                                kind = MediaKind.MANGA,
                                isFavorite = true,
                            ),
                    ),
                ),
        )

    private fun lockedTypeState(locked: Boolean): LibraryState =
        LibraryState(
            works =
                listOf(
                    WorkRecord(
                        work =
                            Work(
                                key = mergeKey,
                                title = "Merge",
                                kind = MediaKind.MANGA,
                                isFavorite = true,
                            ),
                        metadata = WorkMetadata(isContentTypeLocked = locked),
                    ),
                ),
        )

    private fun localV4Metadata(): WorkMetadata =
        WorkMetadata(
            author = "Old author",
            artist = "Old artist",
            description = "Old description",
            genres = listOf("Old genre"),
            status = 1,
            thumbnailUrl = "https://example.test/old",
            dateAdded = 10L,
            chapterFlags = 2,
            viewerFlags = 3,
            lastUpdate = 1234L,
            isInitialized = true,
            isTitleHidden = true,
            filteredScanlators = "filtered",
            scanlatorPriority = "priority",
            smartMergeMode = 2,
            preferredTracker = 1,
            updateStrategy = 3,
            memo = """{"local":true}""",
            isContentTypeLocked = true,
        )

    private fun backupMetadata(): WorkMetadata =
        WorkMetadata(
            author = "New author",
            artist = "New artist",
            description = "New description",
            genres = listOf("New genre"),
            status = 2,
            thumbnailUrl = "https://example.test/new",
            dateAdded = 20L,
            chapterFlags = 4,
            viewerFlags = 5,
        )

    private fun assertLocalMetadataPreserved(
        title: String,
        favorite: Boolean,
        metadata: WorkMetadata,
    ) {
        assertEquals("Old title", title)
        assertFalse(favorite)
        assertEquals("Old author", metadata.author)
        assertEquals("Old artist", metadata.artist)
        assertEquals("Old description", metadata.description)
        assertEquals(listOf("Old genre"), metadata.genres)
        assertEquals(1, metadata.status)
        assertEquals("https://example.test/old", metadata.thumbnailUrl)
    }

    private fun assertBackupFieldsApplied(metadata: WorkMetadata) {
        assertEquals(20L, metadata.dateAdded)
        assertEquals(4, metadata.chapterFlags)
        assertEquals(5, metadata.viewerFlags)
    }

    private fun assertLocalV4FieldsPreserved(metadata: WorkMetadata) {
        assertEquals(1234L, metadata.lastUpdate)
        assertTrue(metadata.isInitialized)
        assertTrue(metadata.isTitleHidden)
        assertEquals("filtered", metadata.filteredScanlators)
        assertEquals("priority", metadata.scanlatorPriority)
        assertEquals(2, metadata.smartMergeMode)
        assertEquals(1, metadata.preferredTracker)
        assertEquals(3, metadata.updateStrategy)
        assertEquals("""{"local":true}""", metadata.memo)
        assertTrue(metadata.isContentTypeLocked)
    }
}
