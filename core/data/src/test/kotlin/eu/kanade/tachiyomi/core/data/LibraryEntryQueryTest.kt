package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

// detekt's ImplicitUnitReturnType skips @Test but flags @ParameterizedTest,
// while tachi-testing requires runTest as an expression body.
@Suppress("ImplicitUnitReturnType")
@OptIn(ExperimentalCoroutinesApi::class)
class LibraryEntryQueryTest {
    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `query maps chapters categories history and tracking for manga and novel`(kind: MediaKind) =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val workId =
                    queries.insertWorkRow(
                        WorkSeed(
                            sourceId = 7L,
                            path = "/work",
                            title = "Work title",
                            kind = kind,
                            author = "Author",
                            artist = "Artist",
                            description = "Description",
                            status = 2L,
                            dateAdded = 100L,
                        ),
                    )

                queries.insertGenreRow(workId = workId, position = 0L, name = "Action")
                queries.insertGenreRow(workId = workId, position = 1L, name = "Drama")
                val categoryId = queries.insertCategoryRow(name = "Reading", kind = kind, order = 2L)

                queries.attachCategory(workId = workId, categoryId = categoryId)
                queries.insertChapterRow(
                    workId = workId,
                    seed =
                        ChapterSeed(
                            path = "/ch1",
                            sourceOrder = 1L,
                            position = 4L,
                            isRead = true,
                            isBookmarked = true,
                        ),
                )
                queries.insertChapterRow(workId = workId, seed = ChapterSeed(path = "/ch2", sourceOrder = 2L))
                queries.insertHistoryRow(workId = workId, chapterPath = "/ch1", lastRead = 999L)
                queries.insertHistoryRow(workId = workId, chapterPath = "/ch2", lastRead = 500L)
                queries.insertTrackingRow(workId = workId, syncId = 2L)
                queries.insertTrackingRow(workId = workId, syncId = 4L, status = 2L)
                val library = LibraryRepository(database, dispatcher)
                val entry = library.getLibraryEntries().single()

                assertMappedEntry(entry = entry, kind = kind, categoryId = categoryId)
                assertMappedChapters(chapters = checkNotNull(library.getWork(entry.key)).chapters, kind = kind)
            }
        }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `favorite works expand per category of their kind and uncategorized stays null`(kind: MediaKind) =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val otherKind =
                when (kind) {
                    MediaKind.MANGA -> MediaKind.NOVEL
                    MediaKind.NOVEL -> MediaKind.MANGA
                }

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val firstId = queries.insertCategoryRow(name = "First", kind = kind, order = 1L)
                val secondId = queries.insertCategoryRow(name = "Second", kind = kind, order = 2L)
                val otherId = queries.insertCategoryRow(name = "Other", kind = otherKind, order = 0L)
                val mangaId = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/same", kind = kind))

                queries.attachCategory(workId = mangaId, categoryId = secondId)
                queries.attachCategory(workId = mangaId, categoryId = firstId)
                queries.attachCategory(workId = mangaId, categoryId = otherId)
                queries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/same", title = "Other format", kind = otherKind))
                queries.insertWorkRow(
                    WorkSeed(sourceId = 3L, path = "/not-favorite", title = "Not favorite", isFavorite = false),
                )
                val entries = LibraryRepository(database, dispatcher).getLibraryEntries()

                assertEquals(3, entries.size)
                val categorized = entries.filter { it.kind == kind }

                assertEquals(listOf("First", "Second"), categorized.map { it.details.category?.name })
                assertEquals(listOf(firstId, secondId), categorized.map { it.details.category?.id })
                val other = entries.single { it.kind == otherKind }

                assertNull(other.details.category)
                assertEquals("/same", other.key.path)
                assertTrue(entries.none { it.title == "Not favorite" })
            }
        }

    private fun assertMappedEntry(
        entry: LibraryEntry,
        kind: MediaKind,
        categoryId: Long,
    ) {
        assertEquals(7L, entry.key.sourceId)
        assertEquals("/work", entry.key.path)
        assertEquals("Work title", entry.title)
        assertEquals(kind, entry.kind)
        assertTrue(entry.work.isFavorite)
        assertEquals(listOf(2, 1, 1), listOf(entry.totalChapters, entry.readCount, entry.bookmarkCount))
        assertEquals("Author", entry.details.credits.author)
        assertEquals("Artist", entry.details.credits.artist)
        assertEquals("Description", entry.details.content.description)
        assertEquals(listOf("Action", "Drama"), entry.details.content.tags)
        assertEquals(PublicationStatus.COMPLETED, entry.details.publication.status)
        assertEquals(SeriesType.MANGA, entry.details.publication.seriesType)
        assertEquals(categoryId, entry.details.category?.id)
        assertEquals("Reading", entry.details.category?.name)
        assertEquals(2, entry.details.category?.order)
        assertEquals(100L, entry.details.activity.dateAdded)
        assertEquals(999L, entry.details.activity.lastReadAt)
        assertEquals(setOf(2L, 4L), entry.details.activity.tracking.trackedBy)
        assertEquals(TrackingStatus.READING, entry.details.activity.tracking.status)
    }

    private fun assertMappedChapters(
        chapters: List<Chapter>,
        kind: MediaKind,
    ) {
        assertEquals(listOf("/ch1", "/ch2"), chapters.map { it.path })
        assertEquals(2L, chapters.last().sourceOrder)
        val expectedPosition =
            when (kind) {
                MediaKind.MANGA -> ReadingPosition.Page(4L)
                MediaKind.NOVEL -> ReadingPosition.Text(4L)
            }

        assertEquals(expectedPosition, chapters.first().position)
    }
}
