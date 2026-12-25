package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class DownloaderTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val indexStore = DownloadIndexStore()
    private val queue = DownloadQueue()
    private val work = testWork()
    private val target = testTarget(work = work)

    @Test
    fun `downloads manga pages into the final directory and updates queue and index`() {
        val pages =
            listOf(
                RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                RemoteFile(url = "https://img/2", fileName = "002.png"),
            )
        val downloader =
            createDownloader(
                content = ChapterContentSource.Manga(pages = pages),
                loader = { url -> if (url.endsWith("1")) byteArrayOf(1) else byteArrayOf(2) },
            )

        downloader.enqueue(listOf(target))

        val outcomes = downloader.runQueued()

        val artifact = (outcomes.single() as DownloadOutcome.Downloaded).artifact
        val chapterDir = layout.chapterDir(work = work, chapter = target.chapter)

        assertEquals(ChapterArtifact(path = chapterDir, isArchive = false), artifact)
        assertArrayEquals(byteArrayOf(1), storage.readBytes(chapterDir.child("001.jpg")))
        assertArrayEquals(byteArrayOf(2), storage.readBytes(chapterDir.child("002.png")))
        assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
        assertEquals(DownloadStatus.DOWNLOADED, queue.find(target.key)?.status)
        assertTrue(isChapterDownloaded(target = target, storage = storage, layout = layout))
    }

    @Test
    fun `downloads novel document and resources into directory`() {
        val document = RemoteFile(url = "https://novel/text", fileName = "content.html")
        val image = RemoteFile(url = "https://novel/img", fileName = "image_001.jpg")
        val downloader =
            createDownloader(
                content = ChapterContentSource.Novel(document = document, resources = listOf(image)),
                loader = { url -> if (url == document.url) "<p>Text</p>".toByteArray() else byteArrayOf(9) },
            )

        downloader.enqueue(listOf(target))

        val outcome = downloader.processNext()

        val chapterDir = layout.chapterDir(work = work, chapter = target.chapter)

        assertTrue(outcome is DownloadOutcome.Downloaded)
        assertArrayEquals("<p>Text</p>".toByteArray(), storage.readBytes(chapterDir.child("content.html")))
        assertArrayEquals(byteArrayOf(9), storage.readBytes(chapterDir.child("image_001.jpg")))
        assertEquals(DownloadStatus.DOWNLOADED, queue.find(target.key)?.status)
    }

    @Test
    fun `downloads manga as a cbz archive and removes temporary artifacts`() {
        val pages =
            listOf(
                RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                RemoteFile(url = "https://img/2", fileName = "002.jpg"),
            )
        val downloader =
            createDownloader(
                content = ChapterContentSource.Manga(pages = pages),
                loader = { url -> if (url.endsWith("1")) byteArrayOf(1) else byteArrayOf(2) },
                options = DownloadOptions(format = DownloadFormat.CBZ),
            )

        downloader.enqueue(listOf(target))

        val outcome = downloader.processNext()

        val archive = layout.chapterArchive(work = work, chapter = target.chapter)

        assertEquals(
            ChapterArtifact(path = archive, isArchive = true),
            ((outcome ?: error("outcome is null")) as DownloadOutcome.Downloaded).artifact,
        )
        val entries = CbzArchive.decode(storage.readBytes(archive) ?: byteArrayOf())

        assertEquals(setOf("001.jpg", "002.jpg"), entries.keys)
        assertArrayEquals(byteArrayOf(2), entries.getValue("002.jpg"))
        assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
        assertFalse(storage.exists(layout.tempArchive(work = work, chapter = target.chapter)))
        assertFalse(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
        assertTrue(isChapterDownloaded(target = target, storage = storage, layout = layout))
    }

    @Test
    fun `partial failure leaves the chapter undownloaded and cleans temporary files`() {
        val pages =
            listOf(
                RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                RemoteFile(url = "https://img/2", fileName = "002.jpg"),
            )
        val downloader =
            createDownloader(
                content = ChapterContentSource.Manga(pages = pages),
                loader = { url ->
                    if (url.endsWith("2")) throw IOException("network died")

                    byteArrayOf(1)
                },
            )

        downloader.enqueue(listOf(target))

        val outcome = downloader.processNext()

        assertEquals(DownloadOutcome.Failed("network died"), outcome)
        assertEquals(DownloadStatus.ERROR, queue.find(target.key)?.status)
        assertEquals("network died", queue.find(target.key)?.error)
        assertNull(layout.findChapterArtifact(work, target.chapter, storage))
        assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
        assertFalse(storage.exists(layout.tempArchive(work = work, chapter = target.chapter)))
        assertTrue(storage.snapshotFiles().isEmpty())
        assertFalse(isChapterDownloaded(target = target, storage = storage, layout = layout))
    }

    @Test
    fun `disk full during write cleans temporary and marks error`() {
        val fullStorage = FakeDownloadStorage(capacityBytes = 4L)
        val fullDownloader =
            createDownloader(
                storage = fullStorage,
                content =
                    ChapterContentSource.Manga(
                        pages =
                            listOf(
                                RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                                RemoteFile(url = "https://img/2", fileName = "002.jpg"),
                            ),
                    ),
                loader = { byteArrayOf(1, 2, 3) },
            )

        fullDownloader.enqueue(listOf(target))

        val outcome = fullDownloader.processNext()

        assertTrue(outcome is DownloadOutcome.Failed)
        val failed = (outcome ?: error("outcome is null")) as DownloadOutcome.Failed

        assertTrue(failed.reason.contains("space"))
        assertFalse(fullStorage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
        assertFalse(fullStorage.exists(layout.tempDir(work = work, chapter = target.chapter)))
        assertTrue(fullStorage.snapshotFiles().isEmpty())
        assertEquals(DownloadStatus.ERROR, fullDownloader.queue.find(target.key)?.status)
    }

    @Test
    fun `a folder that is gone fails with its own reason`() {
        storage.isFolderReachable = false
        val downloader =
            createDownloader(
                content = ChapterContentSource.Manga(pages = listOf(RemoteFile(url = "u", fileName = "001.jpg"))),
                loader = { byteArrayOf(1) },
            )

        downloader.enqueue(listOf(target))

        assertEquals(DownloadOutcome.Failed(DownloadFailures.NO_FOLDER), downloader.processNext())
        assertTrue(storage.snapshotFiles().isEmpty())
    }

    @Test
    fun `low free space fails before creating temporary files`() {
        storage.availableBytesValue = 10L
        var isLoaded = false
        val downloader =
            createDownloader(
                content = ChapterContentSource.Manga(pages = listOf(RemoteFile(url = "u", fileName = "001.jpg"))),
                loader = {
                    isLoaded = true
                    byteArrayOf(1)
                },
                options = DownloadOptions(minFreeBytes = 100L),
            )

        downloader.enqueue(listOf(target))

        val outcome = downloader.processNext()

        assertEquals(DownloadOutcome.Failed("Not enough free space to download"), outcome)
        assertFalse(isLoaded)
        assertTrue(storage.snapshotFiles().isEmpty())
        assertTrue(storage.snapshotDirectories() == setOf(""))
    }

    @Test
    fun `pause during download cleans temporary and resume downloads from the start`() {
        val pages =
            listOf(
                RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                RemoteFile(url = "https://img/2", fileName = "002.jpg"),
            )
        val calls = mutableListOf<String>()
        var isPausedOnce = true
        val downloader =
            createDownloader(
                content = ChapterContentSource.Manga(pages = pages),
                loader = { url ->
                    calls.add(url)

                    if (isPausedOnce) {
                        isPausedOnce = false
                        queue.pause()
                    }

                    byteArrayOf(1)
                },
            )

        downloader.enqueue(listOf(target))

        val paused = downloader.processNext()

        assertEquals(DownloadOutcome.Paused, paused)
        assertTrue(queue.isPaused)
        assertEquals(DownloadStatus.QUEUED, queue.find(target.key)?.status)
        assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
        assertFalse(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
        assertFalse(isChapterDownloaded(target = target, storage = storage, layout = layout))

        queue.resume()
        val outcome = downloader.processNext()

        assertTrue(outcome is DownloadOutcome.Downloaded)
        assertEquals(DownloadStatus.DOWNLOADED, queue.find(target.key)?.status)
        assertTrue(storage.exists(layout.chapterDir(work = work, chapter = target.chapter).child("002.jpg")))
    }

    @Test
    fun `a failed chapter does not stop the next queued chapter`() {
        val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2")
        val resolver =
            ChapterContentResolver { current ->
                if (current.chapter.path == target.chapter.path) {
                    ChapterContentSource.Manga(pages = listOf(RemoteFile(url = "bad", fileName = "001.jpg")))
                } else {
                    ChapterContentSource.Manga(pages = listOf(RemoteFile(url = "good", fileName = "001.jpg")))
                }
            }

        val downloader =
            Downloader(
                storage = storage,
                layout = layout,
                indexStore = indexStore,
                queue = queue,
                source =
                    object : ChapterDownloadSource {
                        override fun resolve(target: DownloadTarget): ChapterContentSource? = resolver.resolve(target)

                        override fun load(url: String): ByteArray =
                            if (url == "bad") throw IOException("failed") else byteArrayOf(1)
                    },
            )

        downloader.enqueue(listOf(target, second))

        val outcomes = downloader.runQueued()

        assertEquals(2, outcomes.size)
        assertTrue(outcomes[0] is DownloadOutcome.Failed)
        assertTrue(outcomes[1] is DownloadOutcome.Downloaded)
        assertEquals(DownloadStatus.ERROR, queue.find(target.key)?.status)
        assertEquals(DownloadStatus.DOWNLOADED, queue.find(second.key)?.status)
    }

    @Test
    fun `enqueue skips downloaded chapters and orders by source order descending`() {
        val first = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1", sourceOrder = 100L)
        val second = testTarget(work = work, chapterPath = "/2", chapterTitle = "Chapter 2", sourceOrder = 10L)
        val third = testTarget(work = work, chapterPath = "/3", chapterTitle = "Chapter 3", sourceOrder = 20L)

        storage.createDirectories(layout.chapterDir(work = work, chapter = first.chapter))
        val downloader =
            createDownloader(
                content = ChapterContentSource.Manga(pages = listOf(RemoteFile(url = "u", fileName = "001.jpg"))),
                loader = { byteArrayOf(1) },
            )

        val added = downloader.enqueue(listOf(second, first, third, third))

        assertEquals(listOf(third.key, second.key), added.map { task -> task.key })
        assertFalse(queue.tasks.any { task -> task.key == first.key })
    }

    @Test
    fun `missing content and empty pages fail gracefully`() {
        val emptyPages =
            createDownloader(
                content = ChapterContentSource.Manga(pages = emptyList()),
                loader = { byteArrayOf(1) },
            )
        val noContent =
            Downloader(
                storage = storage,
                layout = layout,
                indexStore = indexStore,
                queue = queue,
                source =
                    object : ChapterDownloadSource {
                        override fun resolve(target: DownloadTarget): ChapterContentSource? = null

                        override fun load(url: String): ByteArray = byteArrayOf(1)
                    },
            )

        emptyPages.enqueue(listOf(target))
        val emptyOutcome = emptyPages.processNext()

        queue.clear()
        queue.enqueue(listOf(target))
        val missingOutcome = noContent.processNext()

        assertEquals(DownloadOutcome.Failed("No pages to download"), emptyOutcome)
        assertEquals(DownloadOutcome.Failed("No content source"), missingOutcome)
        assertTrue(storage.snapshotFiles().isEmpty())
    }

    @Test
    fun `duplicate file names fail before writing`() {
        val downloader =
            createDownloader(
                content =
                    ChapterContentSource.Manga(
                        pages =
                            listOf(
                                RemoteFile(url = "a", fileName = "001.jpg"),
                                RemoteFile(url = "b", fileName = "001.JPG"),
                            ),
                    ),
                loader = { byteArrayOf(1) },
            )

        downloader.enqueue(listOf(target))

        val outcome = downloader.processNext()

        assertEquals(DownloadOutcome.Failed("Duplicate file names in chapter"), outcome)
        assertTrue(storage.snapshotFiles().isEmpty())
        assertEquals(DownloadStatus.ERROR, queue.find(target.key)?.status)
    }

    @Test
    fun `final move failure cleans temporary artifacts and marks error`() {
        storage.failMoveDestination = layout.chapterDir(work = work, chapter = target.chapter).value
        val downloader =
            createDownloader(
                content = ChapterContentSource.Manga(pages = listOf(RemoteFile(url = "u", fileName = "001.jpg"))),
                loader = { byteArrayOf(1) },
            )

        downloader.enqueue(listOf(target))

        val outcome = downloader.processNext()

        assertEquals(DownloadOutcome.Failed("Simulated move failure"), outcome)
        assertFalse(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
        assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
        assertTrue(storage.snapshotFiles().isEmpty())
        assertFalse(isChapterDownloaded(target = target, storage = storage, layout = layout))
    }

    @Test
    fun `retry after a failure downloads the chapter`() {
        var isFailing = true
        val downloader =
            createDownloader(
                content = ChapterContentSource.Manga(pages = listOf(RemoteFile(url = "u", fileName = "001.jpg"))),
                loader = {
                    if (isFailing) throw IOException("temporary failure")

                    byteArrayOf(1)
                },
            )

        downloader.enqueue(listOf(target))
        downloader.processNext()
        isFailing = false
        queue.retry(target.key)

        val outcome = downloader.processNext()

        assertTrue(outcome is DownloadOutcome.Downloaded)
        assertEquals(DownloadStatus.DOWNLOADED, queue.find(target.key)?.status)
        assertNull(queue.find(target.key)?.error)
    }

    private fun isChapterDownloaded(
        target: DownloadTarget,
        storage: DownloadStorage,
        layout: DownloadLayout,
    ): Boolean = indexStore.withLockedIndex { index -> index.isChapterDownloaded(target, storage, layout) }

    private fun createDownloader(
        storage: DownloadStorage = this.storage,
        content: ChapterContentSource?,
        loader: RemoteFileLoader,
        options: DownloadOptions = DownloadOptions(),
    ): Downloader =
        Downloader(
            storage = storage,
            layout = layout,
            indexStore = indexStore,
            queue = queue,
            source =
                object : ChapterDownloadSource {
                    override fun resolve(target: DownloadTarget): ChapterContentSource? = content

                    override fun load(url: String): ByteArray = loader.load(url)
                },
            options = options,
        )
}
