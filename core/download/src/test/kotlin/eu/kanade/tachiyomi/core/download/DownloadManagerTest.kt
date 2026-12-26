package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadManagerTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val indexStore = DownloadIndexStore()
    private val persistence = FakeDownloadQueuePersistence()
    private val logs = mutableListOf<String>()
    private val work = testWork()
    private val target = testTarget(work = work)

    @Test
    fun `restores persisted order statuses and pause flag`() =
        runTest {
            val queued = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val failed = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
            val downloaded = testTarget(work = work, chapterPath = "/3", chapterTitle = "Chapter 3")
            val tasks =
                listOf(
                    DownloadTask(
                        target = queued,
                        status = DownloadStatus.DOWNLOADING,
                        progress = DownloadProgress(downloadedFiles = 1, totalFiles = 3),
                    ),
                    DownloadTask(
                        target = failed,
                        status = DownloadStatus.ERROR,
                        error = "network down",
                    ),
                    DownloadTask(
                        target = downloaded,
                        status = DownloadStatus.DOWNLOADED,
                        progress = DownloadProgress(downloadedFiles = 1, totalFiles = 1),
                    ),
                )

            storage.createDirectories(layout.chapterDir(work = work, chapter = downloaded.chapter))
            persistence.payload = DownloadQueueCodec.encode(tasks = tasks, isPaused = true)
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.awaitRestored()

            val state = manager.state.value

            assertTrue(state.isPaused)
            assertEquals(listOf(queued.key, failed.key, downloaded.key), state.tasks.map { task -> task.key })
            assertEquals(DownloadStatus.QUEUED, state.tasks[0].status)
            assertEquals(DownloadProgress(), state.tasks[0].progress)
            assertNull(state.tasks[0].error)
            assertEquals(DownloadStatus.ERROR, state.tasks[1].status)
            assertEquals("network down", state.tasks[1].error)
            assertEquals(DownloadStatus.DOWNLOADED, state.tasks[2].status)
        }

    @Test
    fun `restores queued chapters and downloads them in order`() =
        runTest {
            val first = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
            val loaded = mutableListOf<String>()
            val source =
                FakeChapterDownloadSource(
                    content = { current ->
                        ChapterContentSource.Manga(
                            pages =
                                listOf(
                                    RemoteFile(
                                        url = "https://img${current.chapter.path}",
                                        fileName = "001.jpg",
                                    ),
                                ),
                        )
                    },
                    loader = { url ->
                        loaded.add(url)

                        byteArrayOf(1)
                    },
                )
            val tasks = listOf(DownloadTask(target = first), DownloadTask(target = second))

            persistence.payload = DownloadQueueCodec.encode(tasks = tasks, isPaused = false)
            val manager =
                createManager(
                    scope = this,
                    dispatcher = StandardTestDispatcher(testScheduler),
                    source = source,
                    concurrency = DownloadConcurrency(maxConcurrentSources = 1, maxConcurrentPages = 1),
                )

            manager.awaitRestored()
            advanceUntilIdle()

            assertEquals(listOf("https://img/1", "https://img/2"), loaded)
            assertEquals(
                listOf(DownloadStatus.DOWNLOADED, DownloadStatus.DOWNLOADED),
                manager.state.value.tasks
                    .map { task -> task.status },
            )
            assertTrue(isChapterDownloaded(target = first, storage = storage, layout = layout))
            assertTrue(isChapterDownloaded(target = second, storage = storage, layout = layout))
        }

    @Test
    fun `queue operations persist order and restore after process death`() =
        runTest {
            val first = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1", sourceOrder = 30)
            val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2", sourceOrder = 20)
            val third = testTarget(work = work, chapterPath = "/3", chapterTitle = "Chapter 3", sourceOrder = 10)
            val dispatcher = StandardTestDispatcher(testScheduler)
            val manager = createManager(scope = this, dispatcher = dispatcher)

            manager.awaitRestored()
            manager.pause()
            manager.enqueue(listOf(first, second, third))

            assertTrue(manager.moveToBack(first.key))
            assertTrue(manager.moveToFront(third.key))

            val payload = checkNotNull(persistence.payload)
            val restored = createManager(scope = this, dispatcher = dispatcher)

            restored.awaitRestored()

            assertEquals(
                listOf(third.key, second.key, first.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertEquals(
                listOf(third.key, second.key, first.key),
                restored.state.value.tasks
                    .map { task -> task.key },
            )
            assertTrue(restored.state.value.isPaused)
            assertTrue(DownloadQueueCodec.decode(payload) is DownloadQueueDecodeResult.Decoded)
        }

    @Test
    fun `pause during a chapter cleans the partial download and resume completes it`() =
        runTest(UnconfinedTestDispatcher()) {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val pages =
                listOf(
                    RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                    RemoteFile(url = "https://img/2", fileName = "002.jpg"),
                )
            var isPauseRequestedOnSecondPage = true
            var manager: DownloadManager? = null
            val source =
                FakeChapterDownloadSource(
                    content = { ChapterContentSource.Manga(pages = pages) },
                    loader = { url ->
                        if (isPauseRequestedOnSecondPage && url.endsWith("/2")) {
                            val current = checkNotNull(manager)

                            launch(start = CoroutineStart.UNDISPATCHED) { current.pause() }
                        }

                        byteArrayOf(1)
                    },
                )
            val createdManager = createManager(scope = this, dispatcher = dispatcher, source = source)

            manager = createdManager
            createdManager.enqueue(listOf(target))

            assertEquals(
                DownloadStatus.QUEUED,
                createdManager.state.value.tasks
                    .single()
                    .status,
            )
            assertTrue(createdManager.state.value.isPaused)
            assertFalse(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
            assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
            assertFalse(isChapterDownloaded(target = target, storage = storage, layout = layout))

            isPauseRequestedOnSecondPage = false
            createdManager.resume()

            val task =
                createdManager.state.value.tasks
                    .single()

            assertEquals(DownloadStatus.DOWNLOADED, task.status)
            assertEquals(DownloadProgress(downloadedFiles = 2, totalFiles = 2), task.progress)
            assertTrue(isChapterDownloaded(target = target, storage = storage, layout = layout))
            assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
        }

    @Test
    fun `cancel during a chapter removes it and cleans the partial download`() =
        runTest(UnconfinedTestDispatcher()) {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val pages =
                listOf(
                    RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                    RemoteFile(url = "https://img/2", fileName = "002.jpg"),
                )
            var isCancelRequestedOnSecondPage = true
            var manager: DownloadManager? = null
            var isCanceledResult = false
            val source =
                FakeChapterDownloadSource(
                    content = { ChapterContentSource.Manga(pages = pages) },
                    loader = { url ->
                        if (isCancelRequestedOnSecondPage && url.endsWith("/2")) {
                            val current = checkNotNull(manager)

                            launch(start = CoroutineStart.UNDISPATCHED) {
                                isCanceledResult = current.cancel(target.key)
                            }
                        }

                        byteArrayOf(1)
                    },
                )
            val createdManager = createManager(scope = this, dispatcher = dispatcher, source = source)

            manager = createdManager
            createdManager.enqueue(listOf(target))
            isCancelRequestedOnSecondPage = false

            assertTrue(isCanceledResult)
            assertTrue(
                createdManager.state.value.tasks
                    .isEmpty(),
            )
            assertFalse(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
            assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
            assertFalse(isChapterDownloaded(target = target, storage = storage, layout = layout))
        }

    @Test
    fun `retry after a failure downloads the chapter`() =
        runTest {
            var isFailing = true
            val source =
                FakeChapterDownloadSource(
                    loader = {
                        if (isFailing) {
                            throw IOException("network down")
                        }

                        byteArrayOf(1)
                    },
                )
            val manager =
                createManager(
                    scope = this,
                    dispatcher = StandardTestDispatcher(testScheduler),
                    source = source,
                )

            manager.enqueue(listOf(target))
            advanceUntilIdle()

            val failed =
                manager.state.value.tasks
                    .single()

            assertEquals(DownloadStatus.ERROR, failed.status)
            assertEquals("network down", failed.error)
            assertFalse(isChapterDownloaded(target = target, storage = storage, layout = layout))

            isFailing = false
            assertTrue(manager.retry(target.key))
            advanceUntilIdle()

            val downloaded =
                manager.state.value.tasks
                    .single()

            assertEquals(DownloadStatus.DOWNLOADED, downloaded.status)
            assertNull(downloaded.error)
            assertTrue(isChapterDownloaded(target = target, storage = storage, layout = layout))
            assertFalse(manager.retry(target.key))
        }

    @Test
    fun `remove deletes the indexed chapter and keeps foreign files`() =
        runTest {
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.enqueue(listOf(target))
            advanceUntilIdle()
            assertTrue(isChapterDownloaded(target = target, storage = storage, layout = layout))
            val foreign = layout.workDir(work).child("foreign.txt")

            storage.writeBytes(path = foreign, bytes = byteArrayOf(9))

            assertTrue(manager.remove(target.key))

            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertFalse(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
            assertFalse(isChapterDownloaded(target = target, storage = storage, layout = layout))
            assertTrue(storage.exists(foreign))
        }

    @Test
    fun `remove never deletes an artifact missing from the index`() =
        runTest {
            persistence.payload =
                DownloadQueueCodec.encode(tasks = listOf(DownloadTask(target = target)), isPaused = true)
            val chapterDir = layout.chapterDir(work = work, chapter = target.chapter)

            storage.writeBytes(path = chapterDir.child("001.jpg"), bytes = byteArrayOf(1))
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.awaitRestored()

            assertTrue(manager.remove(target.key))
            assertTrue(storage.exists(chapterDir.child("001.jpg")))
        }

    @Test
    fun `removeWork removes its queue tasks and indexed chapters but keeps foreign files`() =
        runTest {
            val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
            val otherWork = testWork(path = "/other", title = "Other")
            val other = testTarget(work = otherWork, chapterPath = "/3", chapterTitle = "Chapter 3")
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.enqueue(listOf(target, second, other))
            advanceUntilIdle()
            val foreign = layout.workDir(work).child("foreign.txt")

            storage.writeBytes(path = foreign, bytes = byteArrayOf(9))

            assertEquals(2, manager.removeWork(work))
            assertEquals(
                listOf(other.key),
                manager.state.value.tasks
                    .map { task -> task.key },
            )
            assertFalse(isChapterDownloaded(target = target, storage = storage, layout = layout))
            assertFalse(isChapterDownloaded(target = second, storage = storage, layout = layout))
            assertTrue(isChapterDownloaded(target = other, storage = storage, layout = layout))
            assertTrue(storage.exists(foreign))
        }

    @Test
    fun `deleteChapter deletes a downloaded chapter the queue no longer holds`() =
        runTest {
            val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.enqueue(listOf(target, second))
            advanceUntilIdle()
            manager.clearCompleted()

            manager.deleteChapter(target)

            assertFalse(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
            assertFalse(isChapterDownloaded(target = target, storage = storage, layout = layout))
            assertTrue(isChapterDownloaded(target = second, storage = storage, layout = layout))
        }

    @Test
    fun `deleteChapter drops a queued chapter from the queue`() =
        runTest {
            persistence.payload =
                DownloadQueueCodec.encode(tasks = listOf(DownloadTask(target = target)), isPaused = true)
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.awaitRestored()
            manager.deleteChapter(target)

            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
        }

    @Test
    fun `clearCompleted removes completed tasks but keeps files`() =
        runTest {
            val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.enqueue(listOf(target, second))
            advanceUntilIdle()

            assertEquals(2, manager.clearCompleted())

            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertTrue(isChapterDownloaded(target = target, storage = storage, layout = layout))
            assertTrue(isChapterDownloaded(target = second, storage = storage, layout = layout))
        }

    @Test
    fun `cleanup removes indexed read and unmatched entries and keeps foreign files`() =
        runTest {
            val read = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val unread = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.enqueue(listOf(read, unread))
            advanceUntilIdle()
            val workDir = layout.workDir(work)
            val orphan = workDir.child("Orphan")

            storage.writeBytes(path = orphan.child("001.jpg"), bytes = byteArrayOf(3))
            indexStore.withLockedIndex { index -> index.addChapter(work, "Orphan") }
            val foreign = workDir.child("Foreign")

            storage.writeBytes(path = foreign.child("001.jpg"), bytes = byteArrayOf(4))

            val removed =
                manager.cleanDownloadedChapters(
                    works =
                        listOf(
                            DownloadCleanupWork(
                                work = work,
                                isFavorite = true,
                                chapters =
                                    listOf(
                                        DownloadCleanupChapter(chapter = read.chapter, isRead = true),
                                        DownloadCleanupChapter(chapter = unread.chapter, isRead = false),
                                    ),
                            ),
                        ),
                    removeRead = true,
                    removeNonFavorites = false,
                )

            assertEquals(2, removed)
            assertFalse(storage.exists(layout.chapterDir(work = work, chapter = read.chapter)))
            assertTrue(storage.exists(layout.chapterDir(work = work, chapter = unread.chapter)))
            assertFalse(storage.exists(orphan))
            assertTrue(storage.exists(foreign.child("001.jpg")))
            assertFalse(isChapterDownloaded(target = read, storage = storage, layout = layout))
            assertTrue(isChapterDownloaded(target = unread, storage = storage, layout = layout))
        }

    @Test
    fun `cleanup keeps favorite works when removing non favorites`() =
        runTest {
            val favorite = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")
            val otherWork = testWork(path = "/other", title = "Other")
            val nonFavorite = testTarget(work = otherWork, chapterPath = "/2", chapterTitle = "Chapter 2")
            val manager = createManager(scope = this, dispatcher = StandardTestDispatcher(testScheduler))

            manager.enqueue(listOf(favorite, nonFavorite))
            advanceUntilIdle()
            val foreign = layout.workDir(otherWork).child("foreign.txt")

            storage.writeBytes(path = foreign, bytes = byteArrayOf(5))

            val removed =
                manager.cleanDownloadedChapters(
                    works =
                        listOf(
                            DownloadCleanupWork(
                                work = work,
                                isFavorite = true,
                                chapters = listOf(DownloadCleanupChapter(chapter = favorite.chapter, isRead = false)),
                            ),
                            DownloadCleanupWork(work = otherWork, isFavorite = false),
                        ),
                    removeRead = false,
                    removeNonFavorites = true,
                )

            assertEquals(1, removed)
            assertTrue(isChapterDownloaded(target = favorite, storage = storage, layout = layout))
            assertFalse(isChapterDownloaded(target = nonFavorite, storage = storage, layout = layout))
            assertTrue(storage.exists(foreign))
        }

    @Test
    @Suppress("LongMethod", "CognitiveComplexMethod") // Blocking source fixture shares one scenario.
    fun `source concurrency limits active sources and runs one chapter per source`() =
        runTest {
            Executors.newFixedThreadPool(4).asCoroutineDispatcher().use { dispatcher ->
                val workA = testWork(source = testSource(id = 1L, name = "A"), path = "/a", title = "A")
                val workB = testWork(source = testSource(id = 2L, name = "B"), path = "/b", title = "B")
                val workC = testWork(source = testSource(id = 3L, name = "C"), path = "/c", title = "C")
                val targets =
                    listOf(
                        testTarget(work = workA, chapterPath = "/a1", chapterTitle = "A1"),
                        testTarget(work = workA, chapterPath = "/a2", chapterTitle = "A2"),
                        testTarget(work = workB, chapterPath = "/b1", chapterTitle = "B1"),
                        testTarget(work = workB, chapterPath = "/b2", chapterTitle = "B2"),
                        testTarget(work = workC, chapterPath = "/c1", chapterTitle = "C1"),
                        testTarget(work = workC, chapterPath = "/c2", chapterTitle = "C2"),
                    )
                val activeBySource = ConcurrentHashMap<Long, AtomicInteger>()
                val maxPerSource = ConcurrentHashMap<Long, AtomicInteger>()
                val activeSources = AtomicInteger()
                val maxSources = AtomicInteger()
                val twoStarted = CompletableDeferred<Unit>()
                val release = CountDownLatch(1)
                val source =
                    FakeChapterDownloadSource(
                        content = { current ->
                            ChapterContentSource.Manga(
                                pages =
                                    listOf(
                                        RemoteFile(
                                            url = "https://img/${current.work.source.id}${current.chapter.path}",
                                            fileName = "001.jpg",
                                        ),
                                    ),
                            )
                        },
                        loader = { url ->
                            val sourceId = url.substringAfter("https://img/").substringBefore("/").toLong()
                            val sourceActive =
                                activeBySource.computeIfAbsent(sourceId) { AtomicInteger() }

                            val currentSourceCount = sourceActive.incrementAndGet()

                            maxPerSource
                                .computeIfAbsent(sourceId) { AtomicInteger() }
                                .updateAndGet { current ->
                                    if (currentSourceCount > current) currentSourceCount else current
                                }

                            val currentSources = activeSources.incrementAndGet()

                            maxSources.updateAndGet { current ->
                                if (currentSources > current) currentSources else current
                            }

                            if (currentSources == 2) {
                                twoStarted.complete(Unit)
                            }

                            release.await()
                            activeSources.decrementAndGet()
                            sourceActive.decrementAndGet()

                            byteArrayOf(1)
                        },
                    )
                val manager =
                    createManager(
                        scope = this,
                        dispatcher = dispatcher,
                        source = source,
                        concurrency = DownloadConcurrency(maxConcurrentSources = 2, maxConcurrentPages = 1),
                    )

                manager.enqueue(targets)
                twoStarted.await()

                assertEquals(2, maxSources.get())
                assertTrue(maxPerSource.values.all { value -> value.get() <= 1 })

                release.countDown()
                manager.state.first { state -> state.tasks.all { task -> task.status == DownloadStatus.DOWNLOADED } }

                assertEquals(2, maxSources.get())
                assertTrue(maxPerSource.values.all { value -> value.get() <= 1 })
            }
        }

    @Test
    fun `page concurrency stays within the configured limit`() =
        runTest {
            Executors.newFixedThreadPool(4).asCoroutineDispatcher().use { dispatcher ->
                val pages =
                    (1..5).map { index ->
                        RemoteFile(url = "https://img/$index", fileName = "00$index.jpg")
                    }

                val active = AtomicInteger()
                val maxActive = AtomicInteger()
                val threeStarted = CompletableDeferred<Unit>()
                val release = CountDownLatch(1)
                val source =
                    FakeChapterDownloadSource(
                        content = { ChapterContentSource.Manga(pages = pages) },
                        loader = {
                            val current = active.incrementAndGet()

                            maxActive.updateAndGet { value -> if (current > value) current else value }

                            if (current == 3) {
                                threeStarted.complete(Unit)
                            }

                            release.await()
                            active.decrementAndGet()

                            byteArrayOf(1)
                        },
                    )
                val manager =
                    createManager(
                        scope = this,
                        dispatcher = dispatcher,
                        source = source,
                        concurrency = DownloadConcurrency(maxConcurrentSources = 1, maxConcurrentPages = 3),
                    )

                manager.enqueue(listOf(target))
                threeStarted.await()

                assertEquals(3, maxActive.get())

                release.countDown()
                manager.state.first { state -> state.tasks.single().status == DownloadStatus.DOWNLOADED }

                assertEquals(3, maxActive.get())
                assertEquals(
                    5,
                    storage.list(layout.chapterDir(work = work, chapter = target.chapter)).size,
                )
            }
        }

    private fun isChapterDownloaded(
        target: DownloadTarget,
        storage: DownloadStorage,
        layout: DownloadLayout,
    ): Boolean = indexStore.withLockedIndex { index -> index.isChapterDownloaded(target, storage, layout) }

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
}
