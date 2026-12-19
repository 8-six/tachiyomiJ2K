package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** The settings rows change the provider's answer; the manager reads it on each start, so no restart is needed. */
@OptIn(ExperimentalCoroutinesApi::class)
class DownloadManagerConcurrencySettingTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()

    @Test
    fun `the source setting limits parallel sources and a raised value applies to the next start`() =
        runTest {
            Executors.newFixedThreadPool(THREADS).asCoroutineDispatcher().use { dispatcher ->
                var setting = DownloadConcurrency(maxConcurrentSources = 1, maxConcurrentPages = 1)
                val release = CountDownLatch(1)
                val source =
                    FakeChapterDownloadSource(
                        loader = { _ ->
                            release.await()
                            byteArrayOf(1)
                        },
                    )
                val manager =
                    DownloadManager(
                        storage = storage,
                        layout = layout,
                        indexStore = DownloadIndexStore(),
                        source = source,
                        persistence = FakeDownloadQueuePersistence(),
                        scope = this,
                        ioDispatcher = dispatcher,
                        concurrencyProvider = { setting },
                    )

                manager.enqueue((1L..3L).map(::targetOfSource))

                assertEquals(1, manager.downloadingCount())

                setting = DownloadConcurrency(maxConcurrentSources = 3, maxConcurrentPages = 1)
                manager.enqueue(listOf(targetOfSource(sourceId = 4L)))

                assertEquals(3, manager.downloadingCount())

                release.countDown()
                manager.state.first { state -> state.tasks.all { task -> task.status == DownloadStatus.DOWNLOADED } }
            }
        }

    @Test
    fun `the page setting limits the pages one chapter loads at once`() =
        runTest {
            Executors.newFixedThreadPool(THREADS).asCoroutineDispatcher().use { dispatcher ->
                val active = AtomicInteger()
                val maxActive = AtomicInteger()
                val twoStarted = CompletableDeferred<Unit>()
                val release = CountDownLatch(1)
                val source =
                    FakeChapterDownloadSource(
                        content = {
                            ChapterContentSource.Manga(
                                pages =
                                    (1..PAGES).map { index ->
                                        RemoteFile(url = "https://img/$index", fileName = "00$index.jpg")
                                    },
                            )
                        },
                        loader = { _ ->
                            val current = active.incrementAndGet()

                            maxActive.accumulateAndGet(current, ::maxOf)

                            if (current == 2) twoStarted.complete(Unit)

                            release.await()
                            active.decrementAndGet()
                            byteArrayOf(1)
                        },
                    )
                val manager =
                    DownloadManager(
                        storage = storage,
                        layout = layout,
                        indexStore = DownloadIndexStore(),
                        source = source,
                        persistence = FakeDownloadQueuePersistence(),
                        scope = this,
                        ioDispatcher = dispatcher,
                        concurrencyProvider = { DownloadConcurrency(maxConcurrentSources = 1, maxConcurrentPages = 2) },
                    )

                manager.enqueue(listOf(targetOfSource(sourceId = 1L)))
                twoStarted.await()
                release.countDown()
                manager.state.first { state -> state.tasks.single().status == DownloadStatus.DOWNLOADED }

                assertEquals(2, maxActive.get())
            }
        }

    private fun DownloadManager.downloadingCount(): Int =
        state.value.tasks.count { task -> task.status == DownloadStatus.DOWNLOADING }

    private fun targetOfSource(sourceId: Long): DownloadTarget =
        testTarget(work = testWork(source = testSource(id = sourceId, name = "Source $sourceId")))

    private companion object {
        const val THREADS = 6
        const val PAGES = 5
    }
}
