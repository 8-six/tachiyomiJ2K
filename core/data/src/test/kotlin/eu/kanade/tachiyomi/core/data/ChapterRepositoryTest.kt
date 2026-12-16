package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChapterRepositoryTest {
    private val key = WorkKey(sourceId = 7L, path = "/work")

    @Test
    fun `chapter v4 fields can be saved updated bookmarked and deleted`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(
                    WorkSeed(sourceId = 7L, path = "/work", kind = MediaKind.MANGA),
                )
                val repository = ChapterRepository(database, dispatcher)
                val chapter =
                    ChapterRecord(
                        path = "/ch1",
                        title = "Chapter 1",
                        sourceOrder = 2L,
                        position = 4L,
                        isRead = true,
                        isBookmarked = true,
                        scanlator = "Scan",
                        bookmarkColor = 3,
                        isBlacklisted = true,
                        dateFetch = 100L,
                        dateUpload = 200L,
                        pagesLeft = 5L,
                        chapterNumber = 12.5,
                        memo = """{"key":"value"}""",
                    )

                val isSaved = repository.saveChapter(key = key, chapter = chapter)
                val stored = repository.getChapter(key = key, chapterPath = "/ch1")
                val updated = chapter.copy(title = "Chapter 1 revised", bookmarkColor = 8, isBlacklisted = false)
                val isUpdated = repository.saveChapter(key = key, chapter = updated)
                val afterUpdate = repository.getChapter(key = key, chapterPath = "/ch1")
                val isBookmarkSet =
                    repository.setChapterBookmark(
                        key = key,
                        chapterPath = "/ch1",
                        isBookmarked = false,
                        bookmarkColor = 0,
                    )
                val afterBookmark = repository.getChapter(key = key, chapterPath = "/ch1")
                val isDeleted = repository.deleteChapter(key = key, chapterPath = "/ch1")
                val isDeletedAgain = repository.deleteChapter(key = key, chapterPath = "/ch1")

                assertTrue(isSaved)
                assertEquals(chapter, stored)
                assertTrue(isUpdated)
                assertEquals(updated, afterUpdate)
                assertTrue(isBookmarkSet)
                assertEquals(false, afterBookmark?.isBookmarked)
                assertEquals(0, afterBookmark?.bookmarkColor)
                assertTrue(isDeleted)
                assertFalse(isDeletedAgain)
                assertNull(repository.getChapter(key = key, chapterPath = "/ch1"))
            }
        }

    @Test
    fun `batch save validates input before inserting and lists chapters in order`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/work"))
                val repository = ChapterRepository(database, dispatcher)
                val duplicate =
                    listOf(
                        ChapterRecord(path = "/ch1", title = "One"),
                        ChapterRecord(path = "/ch1", title = "Duplicate"),
                    )
                val hasNegative = listOf(ChapterRecord(path = "/ch1", title = "One", position = -1L))
                val isDuplicateSaved = repository.saveChapters(key = key, chapters = duplicate)
                val isNegativeSaved = repository.saveChapters(key = key, chapters = hasNegative)
                val isBatchSaved =
                    repository.saveChapters(
                        key = key,
                        chapters =
                            listOf(
                                ChapterRecord(path = "/ch2", title = "Two", sourceOrder = 2L),
                                ChapterRecord(path = "/ch1", title = "One", sourceOrder = 1L),
                            ),
                    )
                val chapters = repository.getChapters(key)
                val isMissingSaved =
                    repository.saveChapter(
                        key = WorkKey(sourceId = 9L, path = "/missing"),
                        chapter = ChapterRecord(path = "/ch1", title = "One"),
                    )

                assertFalse(isDuplicateSaved)
                assertFalse(isNegativeSaved)
                assertTrue(isBatchSaved)
                assertEquals(listOf("/ch1", "/ch2"), chapters.map { it.path })
                assertFalse(isMissingSaved)
                assertTrue(repository.saveChapters(key, emptyList()))
                assertFalse(
                    repository.setChapterBookmark(
                        key = key,
                        chapterPath = "/missing",
                        isBookmarked = true,
                        bookmarkColor = 1,
                    ),
                )
            }
        }
}
