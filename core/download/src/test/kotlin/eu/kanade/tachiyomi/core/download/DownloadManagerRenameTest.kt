package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadManagerRenameTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val persistence = FakeDownloadQueuePersistence()
    private val indexStore = DownloadIndexStore()
    private val work = testWork()
    private val renamed = work.copy(title = "New title")
    private val target = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
    private val renamedChapter = target.chapter.copy(title = "Chapter 1: The start")

    @Test
    fun `a downloaded chapter is still known after its work is renamed and the app starts again`() =
        runTest {
            val manager = createManager(this)

            manager.enqueue(listOf(target))
            manager.state.first { state -> state.tasks.single().status == DownloadStatus.DOWNLOADED }
            manager.renameWork(work = work, title = renamed.title)
            advanceUntilIdle()
            createManager(this).awaitRestored()

            assertTrue(isDownloaded(target.copy(work = renamed)))
        }

    @Test
    fun `a chapter being downloaded ends in the folder of the new title`() =
        runTest {
            val started = CompletableDeferred<Unit>()
            val renameDone = CompletableDeferred<Unit>()
            val source =
                object : ChapterDownloadSource by FakeChapterDownloadSource() {
                    override suspend fun loadContent(
                        url: String,
                        target: DownloadTarget,
                    ): ByteArray {
                        started.complete(Unit)
                        renameDone.await()

                        return byteArrayOf(1)
                    }
                }

            val manager = createManager(this, source = source)

            manager.enqueue(listOf(target))
            started.await()
            manager.renameWork(work = work, title = renamed.title)
            renameDone.complete(Unit)
            manager.state.first { state -> state.tasks.single().status == DownloadStatus.DOWNLOADED }

            assertTrue(isDownloaded(target.copy(work = renamed)))
            assertFalse(storage.exists(layout.chapterDir(work, target.chapter)))
        }

    @Test
    fun `a renamed chapter keeps its download after the app starts again`() =
        runTest {
            val manager = createManager(this)

            manager.enqueue(listOf(target))
            manager.state.first { state -> state.tasks.single().status == DownloadStatus.DOWNLOADED }
            manager.renameChapters(
                work = work,
                chapters = listOf(DownloadChapterMove(source = target.chapter, destination = renamedChapter)),
            )
            advanceUntilIdle()
            val restarted = createManager(this)

            restarted.awaitRestored()

            val task =
                restarted.state.value.tasks
                    .single()

            assertEquals(renamedChapter, task.target.chapter)
            assertTrue(isDownloaded(target.copy(chapter = renamedChapter)))
        }

    private fun isDownloaded(target: DownloadTarget): Boolean =
        indexStore.withLockedIndex { index ->
            index.isChapterDownloaded(target = target, storage = storage, layout = layout)
        }

    private fun createManager(
        scope: TestScope,
        source: ChapterDownloadSource = FakeChapterDownloadSource(),
    ): DownloadManager =
        DownloadManager(
            storage = storage,
            layout = layout,
            indexStore = indexStore,
            source = source,
            persistence = persistence,
            scope = scope,
            ioDispatcher = StandardTestDispatcher(scope.testScheduler),
        )
}
