package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.sql.SQLException

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBulkEditTest {
    private val first = WorkKey(sourceId = 1L, path = "/first")
    private val second = WorkKey(sourceId = 1L, path = "/second")
    private val keys = listOf(first, second)

    @Test
    fun `the dialog opens with what every work shares and leaves mixed values empty`() =
        withEditing { _, editing ->
            editing.custom.edit(key = second, info = WorkCustomInfo(genres = listOf("action", "Drama", "Mine")))
            editing.custom.edit(key = first, info = WorkCustomInfo(genres = listOf("Action", "Comedy", "MINE")))

            val state = editing.bulk.editState(keys + WorkKey(9L, "/missing"))

            assertEquals(PublicationStatus.ONGOING.ordinal, state.commonStatus)
            assertEquals(SeriesType.MANGA, state.commonSeriesType)
            assertEquals(listOf(WorkBulkTag("Action"), WorkBulkTag("MINE", isCustom = true)), state.sharedTags)
            assertEquals(listOf(WorkBulkTag("Action")), state.sourceSharedTags)
            assertEquals(
                SeriesType.WEBTOON,
                editing.bulk.editState(keys = keys, sourceNames = mapOf(1L to "Webtoons")).commonSeriesType,
            )
        }

    @Test
    fun `mixed status and series type read as no common value`() =
        withEditing { _, editing ->
            editing.custom.edit(
                key = second,
                info = WorkCustomInfo(status = PublicationStatus.COMPLETED.ordinal, genres = listOf("Manhwa")),
            )

            val state = editing.bulk.editState(keys)

            assertNull(state.commonStatus)
            assertNull(state.commonSeriesType)
            assertEquals(emptyList<WorkBulkTag>(), state.sharedTags)
        }

    @Test
    fun `tags and status change for every work at once and undo puts each one back`() =
        withEditing { _, editing ->
            editing.custom.edit(key = first, info = WorkCustomInfo(title = "Kept title"))
            val before = keys.map { key -> editing.custom.info(key) }

            val snapshot =
                editing.bulk.editWorks(
                    keys = keys,
                    edit =
                        WorkBulkEdit(
                            status = PublicationStatus.COMPLETED.ordinal,
                            addedTags = listOf(" Drama ", "drama", "ACTION"),
                            removedTags = listOf("comedy"),
                        ),
                )

            assertEquals(2, snapshot.works.size)
            assertEquals(
                WorkCustomInfo(title = "Kept title", status = 2, genres = listOf("Action", "Drama")),
                info(editing, first),
            )
            assertEquals(
                WorkCustomInfo(status = 2, genres = listOf("action", "Romance", "Drama")),
                info(editing, second),
            )

            editing.bulk.restoreWorkEdits(snapshot)

            assertEquals(before, keys.map { key -> editing.custom.info(key) })
            assertNull(editing.custom.info(second))
        }

    @Test
    fun `a status equal to the source and tags back to the source leave no override`() =
        withEditing { _, editing ->
            editing.custom.edit(key = first, info = WorkCustomInfo(status = 3, genres = listOf("Action")))

            val snapshot =
                editing.bulk.editWorks(
                    keys = keys,
                    edit = WorkBulkEdit(status = PublicationStatus.ONGOING.ordinal, areTagsReset = true),
                )

            assertEquals(listOf(first), snapshot.works.map(WorkEditBackup::key))
            assertNull(editing.custom.info(first))

            editing.bulk.restoreWorkEdits(snapshot)

            assertEquals(WorkCustomInfo(status = 3, genres = listOf("Action")), info(editing, first))
        }

    @Test
    fun `resetting keeps a custom cover and the other overrides`() =
        withEditing { _, editing ->
            editing.custom.edit(
                key = first,
                info = WorkCustomInfo(author = "Me", status = 5, genres = listOf("Mine")),
                cover = CoverChange.Replace(byteArrayOf(1, 2, 3)),
            )

            val snapshot =
                editing.bulk.editWorks(
                    keys = listOf(first),
                    edit = WorkBulkEdit(isStatusReset = true, areTagsReset = true),
                )
            val edited = checkNotNull(editing.custom.info(first))

            assertEquals("Me", edited.author)
            assertNull(edited.status)
            assertNull(edited.genres)
            assertNotNull(edited.cover)

            editing.bulk.restoreWorkEdits(snapshot)

            assertEquals(listOf("Mine"), editing.custom.info(first)?.genres)
            assertEquals(5, editing.custom.info(first)?.status)
            assertNotNull(editing.custom.info(first)?.cover)
        }

    @Test
    fun `a series type swaps the type tags and resets the reading mode only when the type changes`() =
        withEditing { database, editing ->
            val queries = database.libraryQueries

            setViewerFlags(queries, first, 3L)
            setViewerFlags(queries, second, 3L)
            editing.custom.edit(key = second, info = WorkCustomInfo(genres = listOf("Webtoon", "Romance", "Korean")))

            val snapshot = editing.bulk.editWorks(keys = keys, edit = WorkBulkEdit(seriesType = SeriesType.WEBTOON))

            assertEquals(listOf("Action", "Comedy", "Webtoon"), info(editing, first).genres)
            assertEquals(listOf("Webtoon", "Romance", "Korean"), info(editing, second).genres)
            assertEquals(listOf(0L, 3L), keys.map { key -> viewerFlags(queries, key) })

            editing.bulk.restoreWorkEdits(snapshot)

            assertNull(editing.custom.info(first))
            assertEquals(listOf(3L, 3L), keys.map { key -> viewerFlags(queries, key) })
        }

    @Test
    fun `resetting the series type brings back the source type tags`() =
        withEditing { database, editing ->
            editing.custom.edit(key = first, info = WorkCustomInfo(genres = listOf("Action", "Comedy", "Manhua")))
            editing.custom.edit(key = second, info = WorkCustomInfo(genres = listOf("Manhwa", "Mine")))
            setViewerFlags(database.libraryQueries, second, 4L)

            editing.bulk.editWorks(keys = keys, edit = WorkBulkEdit(isSeriesTypeReset = true))

            assertNull(editing.custom.info(first))
            assertEquals(listOf("Mine"), info(editing, second).genres)
            assertEquals(0L, viewerFlags(database.libraryQueries, second))
        }

    @Test
    fun `an edit that changes nothing writes nothing`() =
        withEditing { _, editing ->
            val snapshot = editing.bulk.editWorks(keys = keys, edit = WorkBulkEdit(addedTags = listOf("action")))

            assertEquals(WorkEditSnapshot(), snapshot)
            assertTrue(WorkBulkEdit(addedTags = listOf(" ")).isEmpty)
        }

    @Test
    fun `a failed write leaves every work as it was`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val database = TachiDatabase(driver)
                    val editing = LibraryEditingRepository(database, StandardTestDispatcher(testScheduler))

                    seed(database.libraryQueries)
                    driver.failAt(writeNumber = 6)
                    val error =
                        try {
                            editing.bulk.editWorks(
                                keys = keys,
                                edit = WorkBulkEdit(status = 2, addedTags = listOf("New")),
                            )
                            null
                        } catch (caught: SQLException) {
                            caught
                        }

                    driver.disableFailure()
                    assertNotNull(error)
                    assertEquals(listOf(null, null), keys.map { key -> editing.custom.info(key) })
                }
            }
        }

    private suspend fun info(
        editing: LibraryEditingRepository,
        key: WorkKey,
    ): WorkCustomInfo = checkNotNull(editing.custom.info(key = key, withCover = false))

    private fun setViewerFlags(
        queries: LibraryQueries,
        key: WorkKey,
        flags: Long,
    ) {
        val id = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().id

        queries.updateWorkViewerFlags(viewer_flags = flags, id = id)
    }

    private fun viewerFlags(
        queries: LibraryQueries,
        key: WorkKey,
    ): Long = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().viewer_flags

    private fun seed(queries: LibraryQueries) {
        val firstId = queries.insertWorkRow(WorkSeed(path = first.path, status = 1L))
        val secondId = queries.insertWorkRow(WorkSeed(path = second.path, status = 1L))

        queries.insertGenreRow(workId = firstId, position = 0L, name = "Action")
        queries.insertGenreRow(workId = firstId, position = 1L, name = "Comedy")
        queries.insertGenreRow(workId = secondId, position = 0L, name = "action")
        queries.insertGenreRow(workId = secondId, position = 1L, name = "Romance")
    }

    private fun withEditing(block: suspend (TachiDatabase, LibraryEditingRepository) -> Unit) =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                seed(database.libraryQueries)
                block(database, LibraryEditingRepository(database, StandardTestDispatcher(testScheduler)))
            }
        }
}
