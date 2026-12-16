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
class HighlightRepositoryTest {
    private val key = WorkKey(sourceId = 3L, path = "/novel")

    @Test
    fun `highlights are ordered by chapter source order then start offset`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val workId =
                    queries.insertWorkRow(
                        WorkSeed(sourceId = 3L, path = "/novel", title = "Novel", kind = MediaKind.NOVEL),
                    )

                queries.insertChapterRow(workId, ChapterSeed(path = "/ch1", title = "One", sourceOrder = 1L))
                queries.insertChapterRow(workId, ChapterSeed(path = "/ch2", title = "Two", sourceOrder = 2L))
                val repository = HighlightRepository(database, dispatcher)
                val firstId =
                    checkNotNull(
                        repository.addHighlight(
                            highlight(chapterPath = "/ch1", start = 10, end = 20, text = "first"),
                        ),
                    )
                val secondId =
                    checkNotNull(
                        repository.addHighlight(
                            highlight(chapterPath = "/ch2", start = 2, end = 4, text = "second"),
                        ),
                    )
                val thirdId =
                    checkNotNull(
                        repository.addHighlight(
                            highlight(chapterPath = "/ch1", start = 1, end = 5, text = "third"),
                        ),
                    )
                val all = repository.getHighlights(key)
                val chapter = repository.getChapterHighlights(key, "/ch1")

                assertEquals(listOf("/ch2", "/ch1", "/ch1"), all.map { it.chapterPath })
                assertEquals(listOf(2, 1, 10), all.map { it.start })
                assertEquals(listOf(thirdId, firstId), chapter.map { checkNotNull(it.id) })
                assertEquals(
                    listOf(thirdId, firstId),
                    all.filter { it.chapterPath == "/ch1" }.map { checkNotNull(it.id) },
                )
                assertTrue(secondId > firstId)
            }
        }

    @Test
    fun `highlights can be updated and deleted after validation`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val workId =
                    queries.insertWorkRow(
                        WorkSeed(sourceId = 3L, path = "/novel", title = "Novel", kind = MediaKind.NOVEL),
                    )

                queries.insertChapterRow(workId, ChapterSeed(path = "/ch1", title = "One", sourceOrder = 1L))
                val repository = HighlightRepository(database, dispatcher)
                val highlightId =
                    checkNotNull(
                        repository.addHighlight(
                            highlight(chapterPath = "/ch1", start = 10, end = 20, text = "first").copy(
                                color = 1,
                                note = "note",
                                dateCreated = 100L,
                            ),
                        ),
                    )
                val isUpdated = repository.updateHighlight(id = highlightId, color = 4, note = "changed")
                val isMissingUpdated = repository.updateHighlight(id = 999L, color = 2, note = null)
                val isDeleted = repository.deleteHighlight(highlightId)
                val isDeletedAgain = repository.deleteHighlight(highlightId)
                val missingChapterId =
                    repository.addHighlight(
                        highlight(chapterPath = "/missing", start = 0, end = 1, text = "x"),
                    )

                assertTrue(isUpdated)
                assertFalse(isMissingUpdated)
                assertTrue(isDeleted)
                assertFalse(isDeletedAgain)
                assertNull(missingChapterId)
            }
        }

    @Test
    fun `updating a highlight persists color and note`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val workId =
                    queries.insertWorkRow(
                        WorkSeed(sourceId = 3L, path = "/novel", title = "Novel", kind = MediaKind.NOVEL),
                    )

                queries.insertChapterRow(workId, ChapterSeed(path = "/ch1", title = "One", sourceOrder = 1L))
                val repository = HighlightRepository(database, dispatcher)
                val highlightId =
                    checkNotNull(
                        repository.addHighlight(
                            highlight(chapterPath = "/ch1", start = 10, end = 20, text = "first"),
                        ),
                    )

                assertTrue(repository.updateHighlight(id = highlightId, color = 4, note = "changed"))
                val updated = repository.getHighlights(key).single()

                assertEquals(4, updated.color)
                assertEquals("changed", updated.note)
                assertEquals(highlightId, updated.id)
            }
        }

    @Test
    fun `adding a highlight requires an existing work`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val repository = HighlightRepository(database, dispatcher)
                val id =
                    repository.addHighlight(
                        highlight(chapterPath = "/ch1", start = 0, end = 1, text = "text"),
                    )

                assertNull(id)
                assertTrue(repository.getHighlights(key).isEmpty())
            }
        }

    private fun highlight(
        chapterPath: String,
        start: Int,
        end: Int,
        text: String,
    ): HighlightRecord =
        HighlightRecord(
            workKey = key,
            chapterPath = chapterPath,
            start = start,
            end = end,
            text = text,
        )
}
