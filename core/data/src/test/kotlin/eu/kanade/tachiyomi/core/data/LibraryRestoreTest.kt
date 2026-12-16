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
    fun `restoring existing work keeps local v4 fields and updates backup fields`() =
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
                assertBackupFieldsUpdated(title = work.title, favorite = work.favorite, metadata = stored)
                assertLocalV4FieldsPreserved(stored)
            }
        }

    @Test
    fun `rejected kind work does not restore merged members`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries

                queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/merge", kind = MediaKind.NOVEL))
                queries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/member"))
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
                                    mergedMembers = listOf(MergedMemberRecord(memberKey = memberKey)),
                                ),
                            ),
                    )
                val summary = LibraryRepository(database, dispatcher).restore(state)
                val issue = summary.ignored.single()

                assertEquals(0, summary.restoredWorks)
                assertTrue(issue.reason.contains("differs from backup kind"))
                assertTrue(MergeRepository(database, dispatcher).getMembers(mergeKey).isEmpty())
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

    private fun assertBackupFieldsUpdated(
        title: String,
        favorite: Boolean,
        metadata: WorkMetadata,
    ) {
        assertEquals("Restored title", title)
        assertFalse(favorite)
        assertEquals("New author", metadata.author)
        assertEquals("New artist", metadata.artist)
        assertEquals("New description", metadata.description)
        assertEquals(listOf("New genre"), metadata.genres)
        assertEquals(2, metadata.status)
        assertEquals("https://example.test/new", metadata.thumbnailUrl)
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
