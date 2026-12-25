package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadManagerQueueEditTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val indexStore = DownloadIndexStore()
    private val persistence = FakeDownloadQueuePersistence()
    private val work = testWork()
    private val other = testWork(path = "/manga/naruto", title = "Naruto")
    private val first = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
    private val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
    private val third = testTarget(work = other, chapterPath = "/3", chapterTitle = "Chapter 3")

    @Test
    fun `reorder applies the order and persists it`() =
        runTest {
            val manager = createManager(this)

            manager.awaitRestored()
            manager.pause()
            manager.enqueue(listOf(first, second, third))

            manager.reorder(listOf(third.key, first.key))

            val expected = listOf(third.key, first.key, second.key)

            assertEquals(
                expected,
                manager.state.value.tasks
                    .map { task -> task.key },
            )

            val restored = createManager(this)

            restored.awaitRestored()

            assertEquals(
                expected,
                restored.state.value.tasks
                    .map { task -> task.key },
            )
        }

    @Test
    fun `cancelAll removes pending and failed chapters and keeps completed ones`() =
        runTest {
            val manager = createManager(this)

            manager.enqueue(listOf(first))
            advanceUntilIdle()
            manager.pause()
            manager.enqueue(listOf(second, third))

            assertEquals(2, manager.cancelAll())
            assertEquals(
                listOf(first.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertEquals(
                DownloadStatus.DOWNLOADED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
        }

    @Test
    fun `cancelAll on a queue with nothing pending changes nothing`() =
        runTest {
            val manager = createManager(this)

            manager.awaitRestored()

            assertEquals(0, manager.cancelAll())
            assertEquals(null, persistence.payload)
        }

    @Test
    fun `deleteFolders deletes the folder, drops its queued chapters and clears its index entry`() =
        runTest {
            val manager = createManager(this)

            manager.enqueue(listOf(first, third))
            advanceUntilIdle()
            manager.clearCompleted()
            manager.pause()
            manager.enqueue(listOf(second))

            val deleted =
                manager.deleteFolders(
                    folders = listOf(layout.workDir(work)),
                    resolveWork = { key -> listOf(work, other).firstOrNull { candidate -> candidate.key == key } },
                )

            assertEquals(1, deleted)
            assertFalse(storage.exists(layout.workDir(work)))
            assertTrue(storage.exists(layout.workDir(other)))
            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertFalse(isDownloaded(first))
            assertTrue(isDownloaded(third))
        }

    @Test
    fun `deleteFolders on a source folder removes every work below it`() =
        runTest {
            val manager = createManager(this)

            manager.enqueue(listOf(first, third))
            advanceUntilIdle()

            manager.deleteFolders(folders = listOf(layout.sourceDir(work.source))) { key ->
                listOf(work, other).firstOrNull { candidate -> candidate.key == key }
            }

            assertFalse(storage.exists(layout.sourceDir(work.source)))
            assertFalse(isDownloaded(first))
            assertFalse(isDownloaded(third))
            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
        }

    @Test
    fun `what failed on the folder starts again only once the folder answers`() =
        runTest {
            val manager = createManager(this)

            storage.isFolderReachable = false
            manager.enqueue(listOf(first))
            advanceUntilIdle()
            assertEquals(0, manager.retryFolderFailures())
            assertEquals(
                DownloadFailures.NO_FOLDER,
                manager.state.value.tasks
                    .single()
                    .error,
            )

            storage.isFolderReachable = true
            assertEquals(1, manager.retryFolderFailures())
            advanceUntilIdle()

            assertTrue(isDownloaded(first))
        }

    private fun isDownloaded(target: DownloadTarget): Boolean =
        indexStore.withLockedIndex { index -> index.isChapterDownloaded(target, storage, layout) }

    private fun createManager(scope: TestScope): DownloadManager =
        DownloadManager(
            storage = storage,
            layout = layout,
            indexStore = indexStore,
            source = FakeChapterDownloadSource(),
            persistence = persistence,
            scope = scope,
            ioDispatcher = StandardTestDispatcher(scope.testScheduler),
        )
}
