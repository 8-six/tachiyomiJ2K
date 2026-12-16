package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadManagerRegressionTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val indexStore = DownloadIndexStore()
    private val persistence = FakeDownloadQueuePersistence()
    private val logs = mutableListOf<String>()
    private val work = testWork()
    private val target = testTarget(work = work)

    @Test
    fun `canceling a scheduled chapter before it starts releases the source slot`() =
        runTest {
            val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
            val manager =
                createManager(
                    scope = this,
                    dispatcher = UnconfinedTestDispatcher(testScheduler),
                    concurrency = DownloadConcurrency(maxConcurrentSources = 1, maxConcurrentPages = 1),
                )

            manager.enqueue(listOf(target, second))
            assertTrue(manager.cancel(target.key))
            advanceUntilIdle()

            val task =
                manager.state.value.tasks
                    .single()

            assertEquals(second.key, task.key)
            assertEquals(DownloadStatus.DOWNLOADED, task.status)
            assertTrue(isChapterDownloaded(target = second))
        }

    @Test
    fun `cancel after promotion deletes the chapter artifact instead of orphaning it`() =
        runTest {
            val chapterDir = layout.chapterDir(work = work, chapter = target.chapter)
            var manager: DownloadManager? = null
            var isCancelArmed = true

            storage.afterMove = { _, to ->
                if (isCancelArmed && to == chapterDir) {
                    isCancelArmed = false
                    val cancellationDone = CountDownLatch(1)

                    Thread {
                        runBlocking { checkNotNull(manager).cancel(target.key) }
                        cancellationDone.countDown()
                    }.start()
                    check(cancellationDone.await(5, TimeUnit.SECONDS))
                }
            }

            runWithDispatchers { scope, dispatcher ->
                val createdManager = createManager(scope = scope, dispatcher = dispatcher)

                manager = createdManager
                createdManager.enqueue(listOf(target))
            }

            val currentManager = checkNotNull(manager)

            assertTrue(
                currentManager.state.value.tasks
                    .isEmpty(),
            )
            assertFalse(storage.exists(chapterDir))
            assertFalse(isChapterDownloaded(target = target))
            assertTrue(storage.snapshotFiles().isEmpty())
        }

    @Test
    fun `pause after promotion discards the promoted chapter and resumes queued`() =
        runTest {
            val chapterDir = layout.chapterDir(work = work, chapter = target.chapter)
            var manager: DownloadManager? = null
            var isPauseArmed = true

            storage.afterMove = { _, to ->
                if (isPauseArmed && to == chapterDir) {
                    isPauseArmed = false
                    val pauseDone = CountDownLatch(1)

                    Thread {
                        runBlocking { checkNotNull(manager).pause() }
                        pauseDone.countDown()
                    }.start()
                    check(pauseDone.await(5, TimeUnit.SECONDS))
                }
            }

            runWithDispatchers { scope, dispatcher ->
                val createdManager = createManager(scope = scope, dispatcher = dispatcher)

                manager = createdManager
                createdManager.enqueue(listOf(target))
            }

            val currentManager = checkNotNull(manager)
            val task =
                currentManager.state.value.tasks
                    .single()

            assertTrue(currentManager.state.value.isPaused)
            assertEquals(DownloadStatus.QUEUED, task.status)
            assertFalse(storage.exists(chapterDir))
            assertFalse(isChapterDownloaded(target = target))
        }

    @Test
    fun `queue load failure is logged and starts empty`() =
        runTest {
            persistence.loadFailure = IOException("cannot read queue")
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.awaitRestored()

            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertTrue(logs.any { message -> message.contains("Cannot read the download queue") })
        }

    @Test
    fun `queue save failure is logged and keeps in-memory state`() =
        runTest {
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.awaitRestored()
            persistence.saveFailure = IOException("cannot write queue")
            manager.pause()

            assertTrue(manager.state.value.isPaused)
            assertTrue(persistence.savedPayloads.isEmpty())
            assertTrue(logs.any { message -> message.contains("Cannot save the download queue") })
        }

    @Test
    fun `action invoked before restoration waits and mutates the restored queue`() =
        runTest {
            val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
            val tasks =
                listOf(
                    DownloadTask(target = target, status = DownloadStatus.ERROR, error = "failed"),
                    DownloadTask(target = second),
                )

            persistence.payload = DownloadQueueCodec.encode(tasks = tasks, isPaused = true)
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))
            val cancellation = async(start = CoroutineStart.UNDISPATCHED) { manager.cancel(target.key) }

            assertFalse(cancellation.isCompleted)
            advanceUntilIdle()

            assertTrue(cancellation.await())
            assertEquals(
                listOf(second.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertTrue(manager.state.value.isPaused)
        }

    @Test
    fun `corrupt queue file is logged, leaves queue empty and keeps the payload untouched`() =
        runTest {
            val corrupt = "not a tachi download queue"

            persistence.payload = corrupt
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.awaitRestored()

            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertTrue(persistence.savedPayloads.isEmpty())
            assertEquals(corrupt, persistence.payload)
            assertTrue(logs.any { message -> message.contains("Download queue file is corrupt: missing queue header") })
        }

    @Test
    fun `cleanup racing a promoted stale-index chapter does not index a missing artifact`() =
        runTest {
            val chapterDir = layout.chapterDir(work = work, chapter = target.chapter)
            var manager: DownloadManager? = null
            var cleanupCount = -1
            var isHookArmed = true

            indexStore.withLockedIndex { index -> index.addChapter(work, layout.chapterDirName(target.chapter)) }
            storage.afterMove = { _, to ->
                if (isHookArmed && to == chapterDir) {
                    isHookArmed = false
                    val cleanupDone = CountDownLatch(1)

                    Thread {
                        runBlocking {
                            cleanupCount =
                                checkNotNull(manager).cleanDownloadedChapters(
                                    works =
                                        listOf(
                                            DownloadCleanupWork(
                                                work = work,
                                                isFavorite = true,
                                                chapters =
                                                    listOf(
                                                        DownloadCleanupChapter(chapter = target.chapter, isRead = true),
                                                    ),
                                            ),
                                        ),
                                    removeRead = true,
                                    removeNonFavorites = false,
                                )
                        }

                        cleanupDone.countDown()
                    }.start()
                    check(cleanupDone.await(5, TimeUnit.SECONDS))
                }
            }

            runWithDispatchers { scope, dispatcher ->
                val createdManager = createManager(scope = scope, dispatcher = dispatcher)

                manager = createdManager
                createdManager.enqueue(listOf(target))
            }

            val currentManager = checkNotNull(manager)
            val task =
                currentManager.state.value.tasks
                    .single()

            assertEquals(1, cleanupCount)
            assertFalse(storage.exists(chapterDir))
            assertFalse(isChapterDownloaded(target))
            assertEquals(DownloadStatus.ERROR, task.status)
        }

    @Test
    fun `non-IO source failure becomes a failed task with its message`() =
        runTest {
            val source = FakeChapterDownloadSource(loader = { error("source broke") })
            val manager =
                createManager(
                    scope = this,
                    dispatcher = StandardTestDispatcher(testScheduler),
                    source = source,
                )

            manager.enqueue(listOf(target))
            advanceUntilIdle()

            val task =
                manager.state.value.tasks
                    .single()

            assertEquals(DownloadStatus.ERROR, task.status)
            assertEquals("source broke", task.error)
        }

    @Suppress("LongParameterList") // Test factory mirrors the manager collaborators under test.
    private fun createManager(
        scope: CoroutineScope,
        dispatcher: CoroutineDispatcher,
        source: ChapterDownloadSource = FakeChapterDownloadSource(),
        concurrency: DownloadConcurrency = DownloadConcurrency(),
        options: DownloadOptions = DownloadOptions(),
        persistence: DownloadQueuePersistence = this.persistence,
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
            options = options,
            logError = { message, error ->
                logs.add(if (error == null) message else "$message: ${error.message.orEmpty()}")
            },
        )

    private fun runWithDispatchers(block: suspend (CoroutineScope, CoroutineDispatcher) -> Unit) {
        Executors.newFixedThreadPool(2).asCoroutineDispatcher().use { scopeDispatcher ->
            Executors.newFixedThreadPool(2).asCoroutineDispatcher().use { ioDispatcher ->
                val scope = CoroutineScope(SupervisorJob() + scopeDispatcher)
                val scopeJob = checkNotNull(scope.coroutineContext[Job])

                try {
                    runBlocking { block(scope, ioDispatcher) }
                    runBlocking {
                        withTimeout(5_000) {
                            scopeJob.children.toList().joinAll()
                        }
                    }
                } finally {
                    storage.afterMove = null
                    scope.cancel()
                }
            }
        }
    }

    private fun isChapterDownloaded(target: DownloadTarget): Boolean =
        indexStore.withLockedIndex { index ->
            index.isChapterDownloaded(target = target, storage = storage, layout = layout)
        }
}
