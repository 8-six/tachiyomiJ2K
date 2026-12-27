package eu.kanade.tachiyomi.feature.manga.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.merge.MergedChapterPath
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class MergedSourcesViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val driver =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).also { opened ->
            opened.execute(null, "PRAGMA foreign_keys = ON", 0)
        }
    private val database = TachiDatabase(driver)
    private val first = WorkKey(sourceId = 1L, path = "/first")
    private val second = WorkKey(sourceId = 2L, path = "/second")
    private val third = WorkKey(sourceId = 3L, path = "/third")
    private val novel = WorkKey(sourceId = 4L, path = "/novel")
    private val refreshed = mutableListOf<WorkKey>()
    private val deletedDownloads = mutableListOf<List<String>>()

    @AfterEach
    fun close() {
        driver.close()
    }

    @Test
    fun `members load in priority order with source names`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(merged())

            advanceUntilIdle()

            val rows = viewModel.state.value.rows

            assertFalse(viewModel.state.value.isLoading)
            assertEquals(listOf(first, second, third), rows.map { row -> row.key })
            assertEquals(listOf("Source 1", "Source 2", "Source 3"), rows.map { row -> row.sourceName })
            assertEquals(listOf(true, false, false), rows.map { row -> row.isInfo })
        }

    @Test
    fun `two sources of one name show their languages`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(merged(), sourceName = { id -> if (id == 1L) "Comick" else "MangaDex" })

            advanceUntilIdle()

            val names =
                viewModel.state.value.rows
                    .map { row -> row.sourceName }

            assertEquals(listOf("Comick", "MangaDex (L2)", "MangaDex (L3)"), names)
        }

    @Test
    fun `a dragged order is saved once the finger lifts, then the info member and the updates`() =
        runTest(main.testDispatcher) {
            val mergeKey = merged()
            val viewModel = viewModel(mergeKey)
            val stored = suspend { MergeRepository(database, main.testDispatcher).getMembers(mergeKey) }

            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.Moved(key = third, by = -1))
            // Past the end: ignored.
            viewModel.onEvent(MergedSourcesEvent.Moved(key = first, by = -1))
            advanceUntilIdle()

            assertEquals(listOf(first, third, second), keys(viewModel))
            assertEquals(listOf(first, second, third), stored().map { member -> member.memberKey })
            assertEquals(emptyList<WorkKey>(), refreshed)

            viewModel.onEvent(MergedSourcesEvent.OrderSettled)
            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.InfoPicked(third))
            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.UpdatesToggled(second))
            advanceUntilIdle()

            assertEquals(listOf(first, third, second), stored().map { member -> member.memberKey })
            assertEquals(listOf(0, 1, 2), stored().map { member -> member.priority })
            assertEquals(listOf(false, true, false), stored().map { member -> member.isInfo })
            assertEquals(listOf(true, true, false), stored().map { member -> member.getChapterUpdates })
            assertEquals(List(size = 3) { mergeKey }, refreshed)
            assertEquals(listOf(first, third, second), keys(viewModel))
        }

    @Test
    fun `two changes in a row are both kept`() =
        runTest(main.testDispatcher) {
            val mergeKey = merged()
            val viewModel = viewModel(mergeKey)

            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.UpdatesToggled(first))
            viewModel.onEvent(MergedSourcesEvent.UpdatesToggled(second))
            advanceUntilIdle()

            val stored = MergeRepository(database, main.testDispatcher).getMembers(mergeKey)

            assertEquals(listOf(false, false, true), stored.map { member -> member.getChapterUpdates })
            assertFalse(viewModel.state.value.isRefreshing)
        }

    @Test
    fun `a member says how many of its chapters the merge shows, and whether its source is installed`() =
        runTest(main.testDispatcher) {
            val mergeKey = merged()

            storeChapter(mergeKey = mergeKey, memberKey = second)
            storeOwnChapter(second, path = "/1")
            storeOwnChapter(second, path = "/2")

            val viewModel = viewModel(mergeKey, sourceName = { id -> "Source $id".takeIf { id != 3L } })

            advanceUntilIdle()

            val rows = viewModel.state.value.rows

            assertEquals(listOf(0, 1, 0), rows.map { row -> row.usedCount })
            assertEquals(listOf(true, true, false), rows.map { row -> row.isInstalled })
            assertEquals("Source 1, Source 2, 3", viewModel.state.value.sourceNames)
        }

    @Test
    fun `each member shows the chapters it brings, and keeps its color when it moves`() =
        runTest(main.testDispatcher) {
            val mergeKey = merged()

            listOf(1.0, 2.0, 5.0).forEach { number -> storeChapter(mergeKey, first, number) }
            listOf(3.0, 4.5).forEach { number -> storeChapter(mergeKey, second, number) }
            storeChapter(mergeKey, third, number = null)

            val viewModel = viewModel(mergeKey)

            advanceUntilIdle()

            assertEquals(
                listOf(
                    MergedChapterRun(key = first, first = 1.0, last = 2.0, count = 2),
                    MergedChapterRun(key = second, first = 3.0, last = 4.5, count = 2),
                    MergedChapterRun(key = first, first = 5.0, last = 5.0, count = 1),
                ),
                viewModel.state.value.runs,
            )

            viewModel.onEvent(MergedSourcesEvent.Moved(key = third, by = -2))
            viewModel.onEvent(MergedSourcesEvent.OrderSettled)
            advanceUntilIdle()

            val rows = viewModel.state.value.rows

            assertEquals(listOf(third, first, second), rows.map { row -> row.key })
            assertEquals(listOf(2, 0, 1), rows.map { row -> row.colorIndex })
            assertEquals(listOf(1, 3, 2), rows.map { row -> row.usedCount })
            assertEquals(listOf(0, 2, 1), rows.map { row -> row.runs.size })
        }

    @Test
    fun `a new member takes the color of one that left`() {
        val row = MergedSourceRow(key = first, title = "", sourceName = "", isInfo = false, hasChapterUpdates = true)
        val shown = listOf(row, row.copy(key = second, colorIndex = 1))
        val rows = listOf(row.copy(key = third), row.copy(key = second)).coloredAs(shown)

        assertEquals(listOf(0, 1), rows.map { it.colorIndex })
    }

    @Test
    fun `removing asks first and never removes the last member`() =
        runTest(main.testDispatcher) {
            val mergeKey = merged()
            val secondChapter = storeChapter(mergeKey = mergeKey, memberKey = second)
            val viewModel = viewModel(mergeKey)

            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.RemoveAsked(second))

            assertEquals(
                second,
                viewModel.state.value.pendingRemoval
                    ?.key,
            )

            viewModel.onEvent(MergedSourcesEvent.DialogDismissed)
            advanceUntilIdle()

            assertNull(viewModel.state.value.pendingRemoval)
            assertEquals(3, viewModel.state.value.rows.size)

            listOf(second, third, first).forEach { key ->
                viewModel.onEvent(MergedSourcesEvent.RemoveAsked(key))
                viewModel.onEvent(MergedSourcesEvent.RemoveConfirmed)
                advanceUntilIdle()
            }

            assertEquals(
                listOf(first),
                viewModel.state.value.rows
                    .map { row -> row.key },
            )
            assertFalse(viewModel.state.value.isRemovable)
            assertEquals(listOf(listOf(secondChapter), emptyList<String>()), deletedDownloads)
            assertEquals(listOf(mergeKey, mergeKey), refreshed)
        }

    @Test
    fun `unmerging asks first and reports the restored work`() =
        runTest(main.testDispatcher) {
            val mergeKey = merged()
            val chapter = storeChapter(mergeKey = mergeKey, memberKey = third)
            val viewModel = viewModel(mergeKey)

            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.UnmergeAsked)

            assertTrue(viewModel.state.value.isUnmergeAsked)

            viewModel.onEvent(MergedSourcesEvent.UnmergeConfirmed(isKeepingAll = true))
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isUnmergeAsked)
            assertEquals(first, viewModel.state.value.restoredKey)
            assertEquals(
                listOf(true, true, true),
                listOf(first, second, third).map { key ->
                    database.libraryQueries
                        .workByKey(source_id = key.sourceId, path = key.path)
                        .executeAsOne()
                        .favorite
                },
            )
            assertEquals(listOf(listOf(chapter)), deletedDownloads)

            viewModel.onEvent(MergedSourcesEvent.RestoredOpened)

            assertNull(viewModel.state.value.restoredKey)
        }

    @Test
    fun `the picked works merge together, and one that can't be merged is counted`() =
        runTest(main.testDispatcher) {
            listOf(first, second, third).forEach(::storeWork)
            storeWork(novel, kind = "NOVEL")

            val repository = MergeRepository(database, main.testDispatcher)
            val pick =
                MergePickViewModel(baseKey = first, repository = repository, refresh = { key -> refreshed += key })

            advanceUntilIdle()
            listOf(first, third, novel, second, second, second).forEach(pick::toggle)

            // The work itself is never picked, and a second tap takes a pick back.
            assertEquals(listOf(third, novel, second), pick.state.value.picked)

            pick.merge()
            // The picks are being merged: a tap changes nothing.
            pick.toggle(second)
            advanceUntilIdle()

            val result = checkNotNull(pick.state.value.result)
            val mergedKey = checkNotNull(result.mergedKey)

            assertEquals(1, result.rejectedCount)
            assertEquals(
                listOf(first, third, second),
                repository.getMembers(mergedKey).map { member -> member.memberKey },
            )
            // Once, with everything in it.
            assertEquals(listOf(mergedKey), refreshed)

            pick.consumeResult()

            assertNull(pick.state.value.result)
        }

    @Test
    fun `what is merged already can't be picked again, and picks that all fail merge nothing`() =
        runTest(main.testDispatcher) {
            val mergeKey = merged()

            storeWork(novel, kind = "NOVEL")

            val pick =
                MergePickViewModel(
                    baseKey = mergeKey,
                    repository = MergeRepository(database, main.testDispatcher),
                    refresh = { key -> refreshed += key },
                )

            advanceUntilIdle()
            pick.toggle(second)

            assertEquals(setOf(mergeKey, first, second, third), pick.state.value.members)
            assertEquals(emptyList<WorkKey>(), pick.state.value.picked)

            pick.toggle(novel)
            pick.merge()
            advanceUntilIdle()

            assertEquals(MergePickResult(mergedKey = null, rejectedCount = 1), pick.state.value.result)
            assertEquals(emptyList<WorkKey>(), refreshed)
        }

    private fun keys(viewModel: MergedSourcesViewModel): List<WorkKey> =
        viewModel.state.value.rows
            .map { row -> row.key }

    private fun storeWork(
        key: WorkKey,
        kind: String = "MANGA",
    ) {
        database.libraryQueries.insertWork(
            source_id = key.sourceId,
            path = key.path,
            title = "Work ${key.sourceId}",
            kind = kind,
            favorite = true,
            artist = null,
            author = null,
            description = null,
            status = 0L,
            thumbnail_url = null,
            date_added = 0L,
            chapter_flags = 0L,
            viewer_flags = 0L,
        )
    }

    private suspend fun merged(): WorkKey {
        listOf(first, second, third).forEach(::storeWork)

        val repository = MergeRepository(database, main.testDispatcher)
        val mergeKey = checkNotNull(repository.merge(baseKey = first, otherKey = second))

        return checkNotNull(repository.merge(baseKey = mergeKey, otherKey = third))
    }

    private fun viewModel(
        mergeKey: WorkKey,
        sourceName: (Long) -> String? = { sourceId -> "Source $sourceId" },
    ): MergedSourcesViewModel =
        MergedSourcesViewModel(
            mergeKey = mergeKey,
            repository = MergeRepository(database, main.testDispatcher),
            sourceName = sourceName,
            sourceLanguage = { sourceId -> "l$sourceId" },
            refresh = { key -> refreshed += key },
            deleteDownloads = { paths -> deletedDownloads += paths },
        )

    private fun storeChapter(
        mergeKey: WorkKey,
        memberKey: WorkKey,
        number: Double? = 1.0,
    ): String {
        val queries = database.libraryQueries
        val mergeId = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOne().id
        val path = MergedChapterPath.encode(memberKey, "/${number ?: "extra"}")

        queries.insertChapterRecord(
            work_id = mergeId,
            path = path,
            title = "Chapter 1",
            source_order = 0L,
            position = 0L,
            read = false,
            bookmarked = false,
            scanlator = null,
            bookmark_color = 0L,
            blacklisted = false,
            date_fetch = 0L,
            date_upload = 0L,
            pages_left = 0L,
            chapter_number = number,
            memo = "{}",
        )

        return path
    }

    private fun storeOwnChapter(
        memberKey: WorkKey,
        path: String,
    ) {
        val queries = database.libraryQueries

        queries.insertChapter(
            work_id = queries.workByKey(source_id = memberKey.sourceId, path = memberKey.path).executeAsOne().id,
            path = path,
            title = "Chapter $path",
            source_order = 0L,
            position = 0L,
            read = false,
            bookmarked = false,
        )
    }
}
