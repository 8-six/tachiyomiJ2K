package eu.kanade.tachiyomi.core.data.recents

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.insertHistoryRow
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecentsRepositoryTest {
    @Test
    fun `history lists read chapters newest first with the custom title and keeps lost chapters`() =
        withRecents { fixture ->
            val blue = fixture.work(path = "/blue", title = "Blue Period")
            val novel = fixture.work(path = "/novel", title = "Lord of Mysteries", kind = MediaKind.NOVEL)

            fixture.chapters(path = "/blue", ChapterRecord(path = "/b1", title = "Chapter 1", chapterNumber = 1.0))
            fixture.database.libraryQueries.insertHistoryRow(workId = blue, chapterPath = "/b1", lastRead = 100L)
            fixture.database.libraryQueries.insertHistoryRow(workId = novel, chapterPath = "/gone", lastRead = 300L)
            fixture.database.libraryQueries.insertHistoryRow(workId = blue, chapterPath = "/never", lastRead = 0L)
            fixture.database.libraryQueries.insertWorkCustomInfo(
                work_id = blue,
                title = "Blue Period (custom)",
                artist = null,
                author = null,
                description = null,
                status = null,
                genres_overridden = 0L,
                cover = null,
            )

            val history = fixture.repository.historyStream(limit = 10).first()

            assertEquals(listOf("/gone", "/b1"), history.map { entry -> entry.chapterPath })
            assertNull(history.first().chapter)
            assertEquals(MediaKind.NOVEL, history.first().work.kind)
            assertEquals("Blue Period (custom)", history.last().work.title)
            assertEquals(1.0, history.last().chapter?.number)
            assertEquals(
                1,
                fixture.repository
                    .historyStream(limit = 1)
                    .first()
                    .size,
            )
        }

    @Test
    fun `updates list fetched chapters of library works newest first`() =
        withRecents { fixture ->
            fixture.work(path = "/blue", title = "Blue Period")
            fixture.work(path = "/browsed", title = "Browsed", isFavorite = false)
            fixture.chapters(
                path = "/blue",
                ChapterRecord(path = "/b1", title = "Chapter 1", sourceOrder = 1L, dateFetch = 100L),
                ChapterRecord(path = "/b2", title = "Chapter 2", sourceOrder = 0L, dateFetch = 200L),
                ChapterRecord(path = "/b0", title = "Prologue", sourceOrder = 2L),
                ChapterRecord(path = "/hidden", title = "Hidden", dateFetch = 300L, isBlacklisted = true),
            )
            fixture.chapters(path = "/browsed", ChapterRecord(path = "/x1", title = "Elsewhere", dateFetch = 400L))

            val updates = fixture.repository.updatesStream(limit = 10).first()

            assertEquals(listOf("/b2", "/b1"), updates.map { update -> update.chapter.path })
            assertEquals("Blue Period", updates.first().work.title)
        }

    @Test
    fun `updates leave out chapters fetched before the work joined the library`() =
        withRecents { fixture ->
            fixture.work(path = "/blue", title = "Blue Period", dateAdded = 150L)
            fixture.chapters(
                path = "/blue",
                ChapterRecord(path = "/b1", title = "Chapter 1", sourceOrder = 2L, dateFetch = 100L),
                ChapterRecord(path = "/b2", title = "Chapter 2", sourceOrder = 1L, dateFetch = 150L),
                ChapterRecord(path = "/b3", title = "Chapter 3", sourceOrder = 0L, dateFetch = 200L),
            )

            val updates = fixture.repository.updatesStream(limit = 10).first()

            assertEquals(listOf("/b3"), updates.map { update -> update.chapter.path })
        }

    @Test
    fun `additions list library works newest first and leave out browsed ones`() =
        withRecents { fixture ->
            fixture.work(path = "/old", title = "Old", dateAdded = 100L)
            fixture.work(path = "/new", title = "New", dateAdded = 300L)
            fixture.work(path = "/browsed", title = "Browsed", isFavorite = false, dateAdded = 400L)
            fixture.work(path = "/undated", title = "Undated")

            val added = fixture.repository.addedStream(limit = 10).first()

            assertEquals(listOf("New", "Old"), added.map { addition -> addition.work.title })
            assertEquals(300L, added.first().dateAdded)
        }

    @Test
    fun `the next chapter is the first unread one in reading order`() =
        withRecents { fixture ->
            val blue = fixture.work(path = "/blue", title = "Blue Period")
            val done = fixture.work(path = "/done", title = "Done")

            fixture.chapters(
                path = "/blue",
                ChapterRecord(path = "/b3", title = "Chapter 3", sourceOrder = 0L),
                ChapterRecord(path = "/b2", title = "Chapter 2", sourceOrder = 1L),
                ChapterRecord(path = "/b1", title = "Chapter 1", sourceOrder = 2L, isRead = true),
            )
            fixture.chapters(path = "/done", ChapterRecord(path = "/d1", title = "Only", isRead = true))

            val next =
                fixture.repository.nextUnreadChapters(
                    workIds = listOf(blue, done, blue),
                    defaults = ChapterListSettings(),
                    isSmartMergeGlobal = false,
                )

            assertEquals(mapOf(blue to "/b2"), next.mapValues { (_, chapter) -> chapter.path })
        }

    @Test
    fun `the next chapter skips a hidden scanlator`() =
        withRecents { fixture ->
            val blue = fixture.work(path = "/blue", title = "Blue Period")

            fixture.chapters(
                path = "/blue",
                ChapterRecord(path = "/b2", title = "Chapter 2", sourceOrder = 0L, scanlator = "Kept"),
                ChapterRecord(path = "/b1", title = "Chapter 1", sourceOrder = 1L, scanlator = "Hidden"),
            )
            fixture.database.libraryQueries.updateWorkScanlators(
                filtered_scanlators = "Hidden",
                scanlator_priority = null,
                smart_merge_mode = 0L,
                id = blue,
            )

            val next =
                fixture.repository.nextUnreadChapters(
                    workIds = listOf(blue),
                    defaults = ChapterListSettings(),
                    isSmartMergeGlobal = false,
                )

            assertEquals("/b2", next[blue]?.path)
        }

    @Test
    fun `removing a work's history clears every chapter and the stream follows`() =
        withRecents { fixture ->
            val blue = fixture.work(path = "/blue", title = "Blue Period")
            val other = fixture.work(path = "/other", title = "Other")

            fixture.database.libraryQueries.insertHistoryRow(workId = blue, chapterPath = "/b1", lastRead = 100L)
            fixture.database.libraryQueries.insertHistoryRow(workId = blue, chapterPath = "/b2", lastRead = 200L)
            fixture.database.libraryQueries.insertHistoryRow(workId = other, chapterPath = "/o1", lastRead = 50L)

            assertTrue(fixture.repository.deleteWorkHistory(WorkKey(sourceId = 1L, path = "/blue")))
            assertFalse(fixture.repository.deleteWorkHistory(WorkKey(sourceId = 1L, path = "/missing")))
            assertEquals(
                listOf("/o1"),
                fixture.repository
                    .historyStream(limit = 10)
                    .first()
                    .map { it.chapterPath },
            )
        }

    private class Fixture(
        val database: TachiDatabase,
        val repository: RecentsRepository,
        val chapterRepository: ChapterRepository,
    ) {
        fun work(
            path: String,
            title: String,
            kind: MediaKind = MediaKind.MANGA,
            isFavorite: Boolean = true,
            dateAdded: Long = 0L,
        ): Long =
            database.libraryQueries.insertWorkRow(
                WorkSeed(
                    sourceId = 1L,
                    path = path,
                    title = title,
                    kind = kind,
                    isFavorite = isFavorite,
                    dateAdded = dateAdded,
                ),
            )

        suspend fun chapters(
            path: String,
            vararg chapters: ChapterRecord,
        ) {
            assertTrue(chapterRepository.saveChapters(WorkKey(sourceId = 1L, path = path), chapters.toList()))
        }
    }

    private fun withRecents(block: suspend TestScope.(Fixture) -> Unit) =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val fixture =
                    Fixture(
                        database = database,
                        repository = RecentsRepository(database = database, ioDispatcher = dispatcher),
                        chapterRepository = ChapterRepository(database, dispatcher),
                    )

                block(fixture)
            }
        }
}
