package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

// Blocking persistence and real dispatchers exercise cancellation mid-action.
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("CoroutineLaunchedInTestWithoutRunTest")
class DownloadManagerActionCancellationTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val indexStore = DownloadIndexStore()
    private val logs = mutableListOf<String>()
    private val work = testWork()

    private class BlockingQueuePersistence(
        @Volatile var payload: String? = null,
    ) : DownloadQueuePersistence {
        private val saved = mutableListOf<String>()

        @Volatile var saveHook: (() -> Unit)? = null

        override fun load(): String? = payload

        override fun save(payload: String) {
            saveHook?.invoke()
            synchronized(this) {
                this.payload = payload
                saved.add(payload)
            }
        }

        fun savedPayloads(): List<String> = synchronized(this) { saved.toList() }
    }

    @Test
    @Suppress("LongMethod") // Blocking persistence and loader fixtures share the cancellation scenario.
    fun `caller cancellation during cancel save still cancels the old job and starts the next chapter`() =
        runWithDispatchers { scope, _, dispatcher ->
            val persistence = BlockingQueuePersistence()
            val first = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
            val firstStarted = CountDownLatch(1)
            val releaseLoader = CountDownLatch(1)
            val saveEntered = CountDownLatch(1)
            val releaseSave = CountDownLatch(1)
            val moves = mutableListOf<String>()
            val source =
                FakeChapterDownloadSource(
                    content = { current ->
                        ChapterContentSource.Manga(
                            pages =
                                listOf(
                                    RemoteFile(
                                        url = "https://img${current.chapter.path}/1",
                                        fileName = "001.jpg",
                                    ),
                                    RemoteFile(
                                        url = "https://img${current.chapter.path}/2",
                                        fileName = "002.jpg",
                                    ),
                                ),
                        )
                    },
                    loader = { url ->
                        if (url == "https://img/1/2") {
                            firstStarted.countDown()
                            check(releaseLoader.await(5, TimeUnit.SECONDS))
                        }

                        byteArrayOf(1)
                    },
                )
            val manager =
                createManager(
                    scope = scope,
                    dispatcher = dispatcher,
                    persistence = persistence,
                    source = source,
                    concurrency = DownloadConcurrency(maxConcurrentSources = 1, maxConcurrentPages = 1),
                )

            storage.afterMove = { _, to ->
                synchronized(moves) { moves.add(to.value) }
            }

            manager.enqueue(listOf(first, second))
            check(firstStarted.await(5, TimeUnit.SECONDS))
            persistence.saveHook = {
                saveEntered.countDown()
                check(releaseSave.await(5, TimeUnit.SECONDS))
            }

            val action = scope.launch { manager.cancel(first.key) }

            check(saveEntered.await(5, TimeUnit.SECONDS))
            action.cancel()
            releaseSave.countDown()
            action.join()
            releaseLoader.countDown()
            withTimeout(5_000) {
                manager.state.first { state ->
                    state.tasks.singleOrNull()?.key == second.key &&
                        state.tasks.single().status == DownloadStatus.DOWNLOADED
                }
            }

            val firstDir = layout.chapterDir(work = work, chapter = first.chapter).value

            assertFalse(synchronized(moves) { moves.contains(firstDir) })
            assertFalse(storage.exists(layout.chapterDir(work = work, chapter = first.chapter)))
            assertTrue(isChapterDownloaded(second))
        }

    @Test
    fun `caller cancellation during pause save still cancels the active job`() =
        runWithDispatchers { scope, scopeJob, dispatcher ->
            val persistence = BlockingQueuePersistence()
            val target = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val secondPageStarted = CountDownLatch(1)
            val releaseLoader = CountDownLatch(1)
            val saveEntered = CountDownLatch(1)
            val releaseSave = CountDownLatch(1)
            val source =
                FakeChapterDownloadSource(
                    content = {
                        ChapterContentSource.Manga(
                            pages =
                                listOf(
                                    RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                                    RemoteFile(url = "https://img/2", fileName = "002.jpg"),
                                ),
                        )
                    },
                    loader = { url ->
                        if (url == "https://img/2") {
                            secondPageStarted.countDown()
                            check(releaseLoader.await(5, TimeUnit.SECONDS))
                        }

                        byteArrayOf(1)
                    },
                )
            val manager =
                createManager(
                    scope = scope,
                    dispatcher = dispatcher,
                    persistence = persistence,
                    source = source,
                )

            manager.enqueue(listOf(target))
            check(secondPageStarted.await(5, TimeUnit.SECONDS))
            persistence.saveHook = {
                saveEntered.countDown()
                check(releaseSave.await(5, TimeUnit.SECONDS))
            }

            val action = scope.launch { manager.pause() }

            check(saveEntered.await(5, TimeUnit.SECONDS))
            action.cancel()
            releaseSave.countDown()
            action.join()
            releaseLoader.countDown()
            withTimeout(5_000) { scopeJob.children.toList().forEach { child -> child.join() } }

            val task =
                manager.state.value.tasks
                    .single()

            assertTrue(manager.state.value.isPaused)
            assertEquals(DownloadStatus.QUEUED, task.status)
            assertFalse(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
            assertFalse(isChapterDownloaded(target))
        }

    @Test
    fun `caller cancellation during enqueue save still starts the scheduled job`() =
        runWithDispatchers { scope, _, dispatcher ->
            val persistence = BlockingQueuePersistence()
            val target = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val saveEntered = CountDownLatch(1)
            val releaseSave = CountDownLatch(1)
            val manager =
                createManager(
                    scope = scope,
                    dispatcher = dispatcher,
                    persistence = persistence,
                )

            manager.awaitRestored()
            persistence.saveHook = {
                saveEntered.countDown()
                check(releaseSave.await(5, TimeUnit.SECONDS))
            }

            val action = scope.launch { manager.enqueue(listOf(target)) }

            check(saveEntered.await(5, TimeUnit.SECONDS))
            action.cancel()
            releaseSave.countDown()
            action.join()
            withTimeout(2_000) {
                manager.state.first { state ->
                    state.tasks.singleOrNull()?.status == DownloadStatus.DOWNLOADED
                }
            }

            assertTrue(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
            assertTrue(isChapterDownloaded(target))
        }

    @Test
    @Suppress("LongMethod") // Blocking persistence and loader fixtures share the cancellation scenario.
    fun `caller cancellation during removeWork save still cancels its active job and keeps state consistent`() =
        runWithDispatchers { scope, scopeJob, dispatcher ->
            val persistence = BlockingQueuePersistence()
            val first = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val otherWork = testWork(source = testSource(id = 2L, name = "Other"), path = "/other", title = "Other")
            val other = testTarget(work = otherWork, chapterPath = "/2", chapterTitle = "Chapter 2")
            val firstStarted = CountDownLatch(1)
            val releaseLoader = CountDownLatch(1)
            val saveEntered = CountDownLatch(1)
            val releaseSave = CountDownLatch(1)
            val moves = mutableListOf<String>()
            val source =
                FakeChapterDownloadSource(
                    content = { current ->
                        ChapterContentSource.Manga(
                            pages =
                                listOf(
                                    RemoteFile(
                                        url = "https://img/${current.work.source.id}${current.chapter.path}/2",
                                        fileName = "001.jpg",
                                    ),
                                ),
                        )
                    },
                    loader = { url ->
                        if (url == "https://img/42/1/2") {
                            firstStarted.countDown()
                            check(releaseLoader.await(5, TimeUnit.SECONDS))
                        }

                        byteArrayOf(1)
                    },
                )
            val manager =
                createManager(
                    scope = scope,
                    dispatcher = dispatcher,
                    persistence = persistence,
                    source = source,
                    concurrency = DownloadConcurrency(maxConcurrentSources = 1, maxConcurrentPages = 1),
                )

            storage.afterMove = { _, to ->
                synchronized(moves) { moves.add(to.value) }
            }

            manager.enqueue(listOf(first, other))
            check(firstStarted.await(5, TimeUnit.SECONDS))
            persistence.saveHook = {
                saveEntered.countDown()
                check(releaseSave.await(5, TimeUnit.SECONDS))
            }

            val action = scope.launch { manager.removeWork(work) }

            check(saveEntered.await(5, TimeUnit.SECONDS))
            action.cancel()
            releaseSave.countDown()
            action.join()
            releaseLoader.countDown()
            withTimeout(5_000) {
                manager.state.first { state ->
                    state.tasks.singleOrNull()?.key == other.key &&
                        state.tasks.single().status == DownloadStatus.DOWNLOADED
                }
            }

            withTimeout(5_000) { scopeJob.children.toList().forEach { child -> child.join() } }

            val firstDir = layout.chapterDir(work = work, chapter = first.chapter).value
            val saved = persistence.savedPayloads().lastOrNull()
            val savedPayload = saved ?: error("missing saved queue")
            val decoded = DownloadQueueCodec.decode(savedPayload) as DownloadQueueDecodeResult.Decoded

            assertFalse(synchronized(moves) { moves.contains(firstDir) })
            assertTrue(isChapterDownloaded(other))
            assertEquals(manager.state.value.tasks, decoded.tasks)
            assertEquals(manager.state.value.isPaused, decoded.isPaused)
        }

    @Test
    fun `caller cancellation before the action starts leaves the restored queue untouched`() =
        runTest {
            val persistence = BlockingQueuePersistence()
            val target = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val tasks = listOf(DownloadTask(target = target, status = DownloadStatus.ERROR, error = "failed"))

            persistence.payload = DownloadQueueCodec.encode(tasks = tasks, isPaused = false)
            val manager =
                createManager(
                    scope = this,
                    dispatcher = StandardTestDispatcher(testScheduler),
                    persistence = persistence,
                )
            val action = async(start = CoroutineStart.UNDISPATCHED) { manager.pause() }

            action.cancel()
            advanceUntilIdle()

            assertThrows<CancellationException> { action.await() }
            assertFalse(manager.state.value.isPaused)
            assertEquals(tasks, manager.state.value.tasks)
            assertTrue(persistence.savedPayloads().isEmpty())
        }

    private fun isChapterDownloaded(target: DownloadTarget): Boolean =
        indexStore.withLockedIndex { index ->
            index.isChapterDownloaded(target = target, storage = storage, layout = layout)
        }

    @Suppress("LongParameterList") // Test factory mirrors the manager collaborators under test.
    private fun createManager(
        scope: CoroutineScope,
        dispatcher: CoroutineDispatcher,
        persistence: DownloadQueuePersistence,
        source: ChapterDownloadSource = FakeChapterDownloadSource(),
        concurrency: DownloadConcurrency = DownloadConcurrency(),
    ): DownloadManager =
        DownloadManager(
            storage = storage,
            layout = layout,
            indexStore = indexStore,
            source = source,
            persistence = persistence,
            scope = scope,
            ioDispatcher = dispatcher,
            concurrency = concurrency,
            logError = { message, error ->
                logs.add(if (error == null) message else "$message: ${error.message.orEmpty()}")
            },
        )

    private fun runWithDispatchers(block: suspend (CoroutineScope, Job, CoroutineDispatcher) -> Unit) {
        Executors.newFixedThreadPool(4).asCoroutineDispatcher().use { scopeDispatcher ->
            Executors.newFixedThreadPool(4).asCoroutineDispatcher().use { ioDispatcher ->
                val scope = CoroutineScope(SupervisorJob() + scopeDispatcher)
                val scopeJob = checkNotNull(scope.coroutineContext[Job])

                try {
                    runBlocking { block(scope, scopeJob, ioDispatcher) }
                } finally {
                    scope.cancel()
                }
            }
        }
    }
}
