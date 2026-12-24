package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibrarySource
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.SmartMergeMode
import eu.kanade.tachiyomi.domain.library.UpdateStrategy
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryEntryEnrichmentTest {
    @Test
    fun `library entry maps chapters metadata tracking source and update strategy`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val key = WorkKey(sourceId = 7L, path = "/work")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val workId = seedWorkMetadata(database = database, dispatcher = dispatcher, key = key)

                seedCategory(queries = database.libraryQueries, workId = workId)
                seedChapters(database = database, dispatcher = dispatcher, key = key)
                seedTrackingAndHistory(queries = database.libraryQueries, workId = workId)
                val library =
                    LibraryRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        sourceProvider = { sourceId ->
                            LibrarySource(name = "Source $sourceId", languageTag = "pt-BR", isLocal = sourceId == 0L)
                        },
                        downloadedChapters = { workKey -> if (workKey == key) 2 else 0 },
                    )
                val entry = library.getLibraryEntries().single()
                val chapters = checkNotNull(library.getWork(key)).chapters
                val byPath = chapters.associateBy { chapter -> chapter.path }

                assertEquals(workId, entry.id)
                assertEquals(listOf("/ch2", "/ch1"), chapters.map { chapter -> chapter.path })
                assertEquals("A & B", byPath.getValue("/ch1").scanlator)
                assertEquals(12.5, byPath.getValue("/ch1").chapterNumber)
                assertEquals(0xFFE53935.toInt(), byPath.getValue("/ch1").bookmarkColor)
                assertTrue(byPath.getValue("/ch2").isBlacklisted)
                assertEquals(LibrarySource(name = "Source 7", languageTag = "pt-BR"), entry.details.source)
                assertEquals(SeriesType.MANGA, entry.details.publication.seriesType)
                assertEquals("Description", entry.details.content.description)
                assertEquals(listOf("Action"), entry.details.content.tags)
                assertEquals("Reading", entry.details.category?.name)
                assertEquals(2, entry.details.category?.order)
                assertEquals('h', entry.details.category?.mangaSort)
                assertEquals(100L, entry.details.activity.dateAdded)
                assertEquals(1500L, entry.details.activity.lastUpdatedAt)
                assertEquals(800L, entry.details.activity.lastFetchedAt)
                assertEquals(999L, entry.details.activity.lastReadAt)
                assertEquals(999L, entry.details.activity.firstReadAt)
                assertEquals(2, entry.details.activity.downloadedChapters)
                assertEquals(setOf(1L, 2L), entry.details.activity.tracking.trackedBy)
                assertEquals(8.25f, entry.details.activity.tracking.score)
                assertEquals(UpdateStrategy.ONLY_FETCH_ONCE, entry.details.updateStrategy)
                assertEquals("A & B", entry.details.filteredScanlators)
                assertEquals("B & A", entry.details.scanlatorPriority)
                assertEquals(SmartMergeMode.ENABLED, entry.details.smartMergeMode)
                assertEquals(1, entry.totalChapters)
                assertEquals(1, entry.readCount)
                assertEquals(0, entry.unreadCount)
                assertEquals(1, entry.bookmarkCount)
            }
        }

    @Test
    fun `downloaded chapter counts are read after the library transaction closes`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val workId = database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/work"))
                val transactionStates = mutableListOf<Boolean>()

                database.libraryQueries.insertChapterRow(workId = workId, seed = ChapterSeed(path = "/ch1"))
                val library =
                    LibraryRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        sourceProvider = { LibrarySource(name = "Source") },
                        downloadedChapters = { _ ->
                            transactionStates += driver.currentTransaction() != null
                            3
                        },
                    )
                val entry = library.getLibraryEntries().single()

                assertEquals(listOf(false), transactionStates)
                assertEquals(3, entry.details.activity.downloadedChapters)
            }
        }

    private suspend fun seedWorkMetadata(
        database: TachiDatabase,
        dispatcher: CoroutineDispatcher,
        key: WorkKey,
    ): Long {
        val queries = database.libraryQueries
        val workId =
            queries.insertWorkRow(
                WorkSeed(
                    sourceId = 7L,
                    path = "/work",
                    title = "Work",
                    author = "Author",
                    artist = "Artist",
                    description = "Description",
                    status = 2L,
                    dateAdded = 100L,
                ),
            )

        LibraryEditingRepository(database, dispatcher).updateWorkMetadata(
            key = key,
            metadata =
                WorkMetadata(
                    author = "Author",
                    artist = "Artist",
                    description = "Description",
                    genres = listOf("Action"),
                    status = 2,
                    dateAdded = 100L,
                    lastUpdate = 1500L,
                    filteredScanlators = "A & B",
                    scanlatorPriority = "B & A",
                    smartMergeMode = 1,
                    updateStrategy = 1,
                ),
        )

        return workId
    }

    private fun seedCategory(
        queries: LibraryQueries,
        workId: Long,
    ) {
        val categoryId =
            queries.insertCategoryRow(
                name = "Reading",
                kind = MediaKind.MANGA,
                order = 2,
                mangaSort = 'h',
            )

        queries.attachCategory(workId = workId, categoryId = categoryId)
    }

    private suspend fun seedChapters(
        database: TachiDatabase,
        dispatcher: CoroutineDispatcher,
        key: WorkKey,
    ) {
        ChapterRepository(database, dispatcher).saveChapters(
            key = key,
            chapters =
                listOf(
                    ChapterRecord(
                        path = "/ch1",
                        title = "Chapter 1",
                        sourceOrder = 2L,
                        position = 3L,
                        isRead = true,
                        isBookmarked = true,
                        scanlator = "A & B",
                        bookmarkColor = 0xFFE53935.toInt(),
                        dateFetch = 800L,
                        chapterNumber = 12.5,
                    ),
                    ChapterRecord(
                        path = "/ch2",
                        title = "Chapter 2",
                        sourceOrder = 1L,
                        isBlacklisted = true,
                        scanlator = "C",
                        dateFetch = 400L,
                        chapterNumber = 13.0,
                    ),
                ),
        )
    }

    private fun seedTrackingAndHistory(
        queries: LibraryQueries,
        workId: Long,
    ) {
        queries.insertTrackingRow(workId = workId, syncId = 2L, score = 85.0)
        queries.insertTrackingRow(workId = workId, syncId = 1L, score = 8.0)
        queries.insertHistoryRow(workId = workId, chapterPath = "/ch1", lastRead = 999L)
    }
}
