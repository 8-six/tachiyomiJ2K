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
    fun `moving, picking the info member and toggling updates are saved`() =
        runTest(main.testDispatcher) {
            val mergeKey = merged()
            val viewModel = viewModel(mergeKey)

            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.Moved(key = third, isUp = true))
            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.Moved(key = first, isUp = true))
            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.InfoPicked(third))
            advanceUntilIdle()
            viewModel.onEvent(MergedSourcesEvent.UpdatesToggled(second))
            advanceUntilIdle()

            val stored = MergeRepository(database, main.testDispatcher).getMembers(mergeKey)

            assertEquals(listOf(first, third, second), stored.map { member -> member.memberKey })
            assertEquals(listOf(0, 1, 2), stored.map { member -> member.priority })
            assertEquals(listOf(false, true, false), stored.map { member -> member.isInfo })
            assertEquals(listOf(true, true, false), stored.map { member -> member.getChapterUpdates })
            assertEquals(List(size = 3) { mergeKey }, refreshed)
            assertEquals(
                stored.map { member -> member.memberKey },
                viewModel.state.value.rows
                    .map { it.key },
            )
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

            viewModel.onEvent(MergedSourcesEvent.UnmergeConfirmed)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isUnmergeAsked)
            assertEquals(first, viewModel.state.value.restoredKey)
            assertEquals(listOf(listOf(chapter)), deletedDownloads)

            viewModel.onEvent(MergedSourcesEvent.RestoredOpened)

            assertNull(viewModel.state.value.restoredKey)
        }

    @Test
    fun `picking a work merges it, and a pair that can't merge is rejected`() =
        runTest(main.testDispatcher) {
            val mergeKey = merged()
            val pick =
                MergePickViewModel(
                    baseKey = mergeKey,
                    repository = MergeRepository(database, main.testDispatcher),
                    refresh = { key -> refreshed += key },
                )

            pick.pick(mergeKey)
            advanceUntilIdle()

            assertTrue(pick.state.value.isRejected)

            pick.consume()
            pick.pick(first)
            advanceUntilIdle()

            assertEquals(mergeKey, pick.state.value.mergedKey)
            assertFalse(pick.state.value.isRejected)
            // Only the merge that went through is refreshed.
            assertEquals(listOf(mergeKey), refreshed)
        }

    private suspend fun merged(): WorkKey {
        listOf(first, second, third).forEach { key ->
            database.libraryQueries.insertWork(
                source_id = key.sourceId,
                path = key.path,
                title = "Work ${key.sourceId}",
                kind = "MANGA",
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

        val repository = MergeRepository(database, main.testDispatcher)
        val mergeKey = checkNotNull(repository.merge(baseKey = first, otherKey = second))

        return checkNotNull(repository.merge(baseKey = mergeKey, otherKey = third))
    }

    private fun viewModel(mergeKey: WorkKey): MergedSourcesViewModel =
        MergedSourcesViewModel(
            mergeKey = mergeKey,
            repository = MergeRepository(database, main.testDispatcher),
            sourceName = { sourceId -> "Source $sourceId" },
            refresh = { key -> refreshed += key },
            deleteDownloads = { paths -> deletedDownloads += paths },
        )

    private fun storeChapter(
        mergeKey: WorkKey,
        memberKey: WorkKey,
    ): String {
        val queries = database.libraryQueries
        val mergeId = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOne().id
        val path = MergedChapterPath.encode(memberKey, "/1")

        queries.insertChapter(
            work_id = mergeId,
            path = path,
            title = "Chapter 1",
            source_order = 0L,
            position = 0L,
            read = false,
            bookmarked = false,
        )

        return path
    }
}
