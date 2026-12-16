package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadManagerNetworkPolicyTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val indexStore = DownloadIndexStore()
    private val persistence = FakeDownloadQueuePersistence()
    private val work = testWork()
    private val target = testTarget(work = work)

    @Test
    fun `blocked network requeues without pausing and allowed network resumes`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val loadCalls = AtomicInteger()
            var isAllowed = true
            val source =
                object : ChapterDownloadSource {
                    override fun resolve(target: DownloadTarget): ChapterContentSource =
                        ChapterContentSource.Manga(
                            pages = listOf(RemoteFile(url = "https://img/1", fileName = "001.jpg")),
                        )

                    override fun load(url: String): ByteArray = error("Synchronous load must not be used")

                    override suspend fun loadContent(
                        url: String,
                        target: DownloadTarget,
                    ): ByteArray {
                        if (loadCalls.incrementAndGet() == 1) gate.await()

                        return "page".encodeToByteArray()
                    }
                }

            val manager =
                DownloadManager(
                    storage = storage,
                    layout = layout,
                    indexStore = indexStore,
                    source = source,
                    persistence = persistence,
                    scope = this,
                    ioDispatcher = StandardTestDispatcher(testScheduler),
                    concurrency = DownloadConcurrency(maxConcurrentSources = 1, maxConcurrentPages = 1),
                    networkAllowed = { isAllowed },
                )

            manager.awaitRestored()
            manager.enqueue(listOf(target))
            advanceUntilIdle()

            assertEquals(
                DownloadStatus.DOWNLOADING,
                manager.state.value.tasks
                    .single()
                    .status,
            )
            assertFalse(manager.state.value.isPaused)
            isAllowed = false
            manager.refreshNetworkPolicy()
            advanceUntilIdle()

            val blocked = manager.state.value

            assertFalse(blocked.isPaused)
            assertEquals(DownloadStatus.QUEUED, blocked.tasks.single().status)
            assertEquals(1, loadCalls.get())
            isAllowed = true
            manager.refreshNetworkPolicy()
            advanceUntilIdle()

            val resumed = manager.state.value

            assertEquals(DownloadStatus.DOWNLOADED, resumed.tasks.single().status)
            assertEquals(2, loadCalls.get())
            assertTrue(storage.exists(layout.chapterDir(work, target.chapter).child("001.jpg")))
        }

    @Test
    fun `repeated refresh with unchanged network does not persist the queue again`() =
        runTest {
            val source = FakeChapterDownloadSource()
            val manager =
                DownloadManager(
                    storage = storage,
                    layout = layout,
                    indexStore = indexStore,
                    source = source,
                    persistence = persistence,
                    scope = this,
                    ioDispatcher = StandardTestDispatcher(testScheduler),
                    networkAllowed = { false },
                )

            manager.awaitRestored()
            manager.enqueue(listOf(target))
            val savesAfterEnqueue = persistence.savedPayloads.size

            assertTrue(savesAfterEnqueue > 0)
            repeat(5) { manager.refreshNetworkPolicy() }

            assertEquals(savesAfterEnqueue, persistence.savedPayloads.size)
        }

    @Test
    fun `enqueue on a blocked network keeps the chapter queued`() =
        runTest {
            val source =
                FakeChapterDownloadSource(
                    content = {
                        error("Source must not resolve while the network is blocked")
                    },
                )
            val manager =
                DownloadManager(
                    storage = storage,
                    layout = layout,
                    indexStore = indexStore,
                    source = source,
                    persistence = persistence,
                    scope = this,
                    ioDispatcher = StandardTestDispatcher(testScheduler),
                    networkAllowed = { false },
                )

            manager.awaitRestored()
            manager.enqueue(listOf(target))
            advanceUntilIdle()

            assertFalse(manager.state.value.isPaused)
            assertEquals(
                DownloadStatus.QUEUED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
        }
}
