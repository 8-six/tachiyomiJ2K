package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadManagerDynamicPolicyTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val work = testWork()

    @Test
    fun `options provider is consulted for each enqueued chapter`() =
        runTest {
            var options = DownloadOptions(format = DownloadFormat.DIRECTORY)
            val manager =
                DownloadManager(
                    storage = storage,
                    layout = layout,
                    indexStore = DownloadIndexStore(),
                    source = FakeChapterDownloadSource(),
                    persistence = FakeDownloadQueuePersistence(),
                    scope = this,
                    ioDispatcher = StandardTestDispatcher(testScheduler),
                    optionsProvider = { options },
                )
            val first = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")

            manager.enqueue(listOf(first))
            advanceUntilIdle()
            assertTrue(storage.exists(layout.chapterDir(work, first.chapter)))

            options = DownloadOptions(format = DownloadFormat.CBZ)
            manager.enqueue(listOf(second))
            advanceUntilIdle()
            assertTrue(storage.exists(layout.chapterArchive(work, second.chapter)))
        }
}
