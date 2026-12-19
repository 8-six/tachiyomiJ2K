package eu.kanade.tachiyomi.core.data.update

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.insertGenreRow
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.database.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SourceDetailsSyncTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")

    @Test
    fun `details are written with genres in order and the work marked initialized`() =
        runTest {
            withQueries(StandardTestDispatcher(testScheduler)) { queries, sync ->
                val workId = queries.insertWorkRow(WorkSeed(author = "Old author"))

                queries.insertGenreRow(workId = workId, position = 0L, name = "Old")
                val isWritten =
                    sync.updateDetails(
                        key = key,
                        details =
                            SourceWorkDetails(
                                title = "New title",
                                author = "Author",
                                artist = "Artist",
                                description = "Text",
                                genres = listOf("Action", "Drama"),
                                status = 2,
                                thumbnailUrl = "https://cover/1",
                            ),
                        refreshCover = false,
                    )
                val work = work(queries)

                assertTrue(isWritten)
                assertEquals("New title", work.title)
                assertEquals("Author", work.author)
                assertEquals("Artist", work.artist)
                assertEquals("Text", work.description)
                assertEquals(2L, work.status)
                assertEquals("https://cover/1", work.thumbnail_url)
                assertTrue(work.initialized)
                assertEquals(listOf("Action", "Drama"), queries.genresByWork(workId).executeAsList())
            }
        }

    @Test
    fun `missing source values keep the stored ones`() =
        runTest {
            withQueries(StandardTestDispatcher(testScheduler)) { queries, sync ->
                val workId =
                    queries.insertWorkRow(
                        WorkSeed(title = "Stored", author = "A", artist = "B", description = "D", status = 1L),
                    )

                queries.insertGenreRow(workId = workId, position = 0L, name = "Kept")
                sync.updateDetails(key = key, details = SourceWorkDetails(title = " "), refreshCover = true)
                val work = work(queries)

                assertEquals("Stored", work.title)
                assertEquals("A", work.author)
                assertEquals("B", work.artist)
                assertEquals("D", work.description)
                assertEquals(0L, work.status)
                assertEquals(listOf("Kept"), queries.genresByWork(workId).executeAsList())
            }
        }

    @Test
    fun `the stored cover only changes on refresh`() =
        runTest {
            withQueries(StandardTestDispatcher(testScheduler)) { queries, sync ->
                queries.insertWorkRow(WorkSeed())
                val details = SourceWorkDetails(title = "Work", thumbnailUrl = "https://cover/1")

                sync.updateDetails(key = key, details = details, refreshCover = false)
                sync.updateDetails(key = key, details = details.copy(thumbnailUrl = "https://cover/2"), false)
                val afterKeep = work(queries).thumbnail_url

                sync.updateDetails(key = key, details = details.copy(thumbnailUrl = null), refreshCover = true)
                val afterNull = work(queries).thumbnail_url

                sync.updateDetails(key = key, details = details.copy(thumbnailUrl = "https://cover/3"), true)

                assertEquals("https://cover/1", afterKeep)
                assertEquals("https://cover/1", afterNull)
                assertEquals("https://cover/3", work(queries).thumbnail_url)
            }
        }

    @Test
    fun `a cover refresh changes only the cover`() =
        runTest {
            withQueries(StandardTestDispatcher(testScheduler)) { queries, sync ->
                queries.insertWorkRow(WorkSeed(title = "Stored", author = "A"))

                val isWritten = sync.updateCover(key = key, thumbnailUrl = "https://cover/new")
                val isMissingWritten =
                    sync.updateCover(key = WorkKey(sourceId = 1L, path = "/missing"), thumbnailUrl = "https://x")
                val work = work(queries)

                assertTrue(isWritten)
                assertFalse(isMissingWritten)
                assertEquals("https://cover/new", work.thumbnail_url)
                assertEquals("Stored", work.title)
                assertEquals("A", work.author)
            }
        }

    @Test
    fun `custom info stays apart and an unknown work is reported`() =
        runTest {
            withQueries(StandardTestDispatcher(testScheduler)) { queries, sync ->
                val workId = queries.insertWorkRow(WorkSeed())

                queries.insertWorkCustomInfo(
                    work_id = workId,
                    title = "Custom",
                    artist = null,
                    author = "Custom author",
                    description = null,
                    status = 3L,
                    genres_overridden = 1L,
                    cover = null,
                )
                queries.insertWorkCustomGenre(work_id = workId, position = 0L, name = "Mine")
                val isWritten =
                    sync.updateDetails(
                        key = key,
                        details = SourceWorkDetails(title = "Source", author = "Source author", genres = listOf("X")),
                        refreshCover = false,
                    )
                val isMissingWritten =
                    sync.updateDetails(
                        key = WorkKey(sourceId = 1L, path = "/missing"),
                        details = SourceWorkDetails(title = "Source"),
                        refreshCover = true,
                    )
                val custom = queries.customInfoByWork(workId).executeAsOne()

                assertTrue(isWritten)
                assertFalse(isMissingWritten)
                assertEquals("Source", work(queries).title)
                assertEquals("Custom", custom.title)
                assertEquals("Custom author", custom.author)
                assertEquals(3L, custom.status)
                assertEquals(listOf("Mine"), queries.customGenresByWork(workId).executeAsList())
            }
        }

    private fun work(queries: LibraryQueries): Work =
        queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne()

    private suspend fun withQueries(
        dispatcher: CoroutineDispatcher,
        block: suspend (LibraryQueries, SourceChapterSync) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)

            block(database.libraryQueries, SourceChapterSync(database, dispatcher))
        }
    }
}
