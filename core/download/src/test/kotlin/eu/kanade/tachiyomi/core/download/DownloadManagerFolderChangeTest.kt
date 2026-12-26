package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadManagerFolderChangeTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val indexStore = DownloadIndexStore()
    private val persistence = FakeDownloadQueuePersistence()
    private val work = testWork()
    private val first = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
    private val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")

    @Test
    fun `a completed chapter present in the folder is restored and kept`() =
        runTest {
            storage.writeBytes(
                layout.chapterDir(work = work, chapter = second.chapter).child("001.jpg"),
                byteArrayOf(1),
            )
            indexStore.withLockedIndex { index -> index.addChapter(work, layout.chapterDirName(second.chapter)) }
            persistence.payload =
                DownloadQueueCodec.encode(
                    tasks = listOf(DownloadTask(target = second, status = DownloadStatus.DOWNLOADED)),
                    isPaused = false,
                )
            val manager = createManager(this)

            manager.awaitRestored()

            assertEquals(
                listOf(second.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertEquals(
                DownloadStatus.DOWNLOADED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
            assertTrue(isDownloaded(second))
            assertTrue(storage.exists(layout.chapterDir(work = work, chapter = second.chapter)))
        }

    @Test
    fun `a completed chapter missing from the folder leaves the queue and index and can download again`() =
        runTest {
            indexStore.withLockedIndex { index -> index.addChapter(work, layout.chapterDirName(second.chapter)) }
            persistence.payload =
                DownloadQueueCodec.encode(
                    tasks = listOf(DownloadTask(target = second, status = DownloadStatus.DOWNLOADED)),
                    isPaused = false,
                )
            val manager = createManager(this)

            manager.awaitRestored()

            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertFalse(isDownloaded(second))
            assertEquals(0, indexStore.withLockedIndex { index -> index.getDownloadCount(work) })
            val decoded = DownloadQueueCodec.decode(checkNotNull(persistence.payload))

            assertTrue((decoded as DownloadQueueDecodeResult.Decoded).tasks.isEmpty())

            manager.enqueue(listOf(second))
            advanceUntilIdle()

            assertEquals(
                DownloadStatus.DOWNLOADED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
            assertTrue(isDownloaded(second))
            assertTrue(storage.exists(layout.chapterDir(work = work, chapter = second.chapter)))
        }

    @Test
    fun `a completed chapter whose folder cannot be read stays in the queue and index`() =
        runTest {
            storage.isFolderReachable = false
            indexStore.withLockedIndex { index -> index.addChapter(work, layout.chapterDirName(second.chapter)) }
            persistence.payload =
                DownloadQueueCodec.encode(
                    tasks = listOf(DownloadTask(target = second, status = DownloadStatus.DOWNLOADED)),
                    isPaused = false,
                )
            val manager = createManager(this)

            manager.awaitRestored()

            assertEquals(
                listOf(second.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertTrue(isDownloaded(second))

            assertEquals(null, manager.refreshIndex(listOf(work), isOtherFolder = true))
            assertEquals(
                listOf(second.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertTrue(isDownloaded(second))
        }

    @Test
    fun `changing folders drops the old chapter, keeps the new one and downloads the missing one there`() =
        runTest {
            storage.writeBytes(
                layout.chapterDir(work = work, chapter = first.chapter).child("001.jpg"),
                byteArrayOf(1),
            )
            indexStore.withLockedIndex { index ->
                index.addChapter(work, layout.chapterDirName(first.chapter))
                index.addChapter(work, layout.chapterDirName(second.chapter))
            }

            persistence.payload =
                DownloadQueueCodec.encode(
                    tasks =
                        listOf(
                            DownloadTask(target = first, status = DownloadStatus.DOWNLOADED),
                            DownloadTask(target = second, status = DownloadStatus.DOWNLOADED),
                        ),
                    isPaused = false,
                )
            val manager = createManager(this)

            manager.awaitRestored()

            assertEquals(
                listOf(first.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertEquals(
                mapOf(work.key to setOf(layout.chapterDirName(first.chapter).lowercase())),
                indexStore.withLockedIndex { index -> index.snapshot() },
            )
            assertTrue(isDownloaded(first))
            assertFalse(isDownloaded(second))

            assertEquals(1, manager.refreshIndex(works = listOf(work), isOtherFolder = true))
            assertEquals(
                listOf(first.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertTrue(isDownloaded(first))

            manager.enqueue(listOf(second))
            advanceUntilIdle()

            assertEquals(
                listOf(first.key, second.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertTrue(
                manager.state.value.tasks
                    .all { task -> task.status == DownloadStatus.DOWNLOADED },
            )
            assertTrue(storage.exists(layout.chapterDir(work = work, chapter = first.chapter).child("001.jpg")))
            assertTrue(storage.exists(layout.chapterDir(work = work, chapter = second.chapter)))
            assertTrue(isDownloaded(second))
        }

    @Test
    fun `refreshing after an external delete removes the completed task and lets it download again`() =
        runTest {
            val manager = createManager(this)

            manager.enqueue(listOf(second))
            advanceUntilIdle()
            assertEquals(
                DownloadStatus.DOWNLOADED,
                manager.state.value.tasks
                    .single()
                    .status,
            )

            assertTrue(storage.delete(layout.chapterDir(work = work, chapter = second.chapter)))
            assertEquals(0, manager.refreshIndex(listOf(work)))

            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertFalse(isDownloaded(second))

            manager.enqueue(listOf(second))
            advanceUntilIdle()

            assertEquals(
                DownloadStatus.DOWNLOADED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
            assertTrue(isDownloaded(second))
            assertNotNull(storage.readBytes(layout.chapterDir(work = work, chapter = second.chapter).child("001.jpg")))
        }

    private fun isDownloaded(target: DownloadTarget): Boolean =
        indexStore.withLockedIndex { index ->
            index.isChapterDownloaded(target = target, storage = storage, layout = layout)
        }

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
