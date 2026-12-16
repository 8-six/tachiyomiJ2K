package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class DownloaderConcurrentTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val indexStore = DownloadIndexStore()
    private val queue = DownloadQueue()
    private val work = testWork()
    private val target = testTarget(work = work)

    @Test
    fun `concurrent download reports progress and writes the chapter`() =
        runTest {
            val pages =
                listOf(
                    RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                    RemoteFile(url = "https://img/2", fileName = "002.jpg"),
                )
            val progress = mutableListOf<DownloadProgress>()
            val downloader =
                createDownloader(
                    content = ChapterContentSource.Manga(pages = pages),
                    loader = { url -> if (url.endsWith("/1")) byteArrayOf(1) else byteArrayOf(2) },
                )

            val outcome =
                downloader.download(
                    target = target,
                    maxConcurrentPages = 1,
                    onProgress = { current -> progress.add(current) },
                )
            val artifact = (outcome as DownloadOutcome.Downloaded).artifact

            assertTrue(progress.contains(DownloadProgress(downloadedFiles = 2, totalFiles = 2)))
            assertEquals(3, progress.size)
            assertEquals(DownloadProgress(downloadedFiles = 0, totalFiles = 2), progress.first())
            assertEquals(DownloadProgress(downloadedFiles = 2, totalFiles = 2), progress.last())
            assertEquals(layout.chapterDir(work = work, chapter = target.chapter), artifact.path)
            assertTrue(storage.exists(artifact.path.child("001.jpg")))
            assertTrue(storage.exists(artifact.path.child("002.jpg")))
            assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
        }

    @Test
    fun `cancellation during a page fetch propagates and cleans temporary files`() =
        runTest {
            val pages =
                listOf(
                    RemoteFile(url = "https://img/1", fileName = "001.jpg"),
                    RemoteFile(url = "https://img/2", fileName = "002.jpg"),
                )
            val downloader =
                createDownloader(
                    content = ChapterContentSource.Manga(pages = pages),
                    loader = { url ->
                        if (url.endsWith("/2")) {
                            throw CancellationException("cancelled by source")
                        }

                        byteArrayOf(1)
                    },
                )

            val thrown =
                assertThrows<CancellationException> {
                    downloader.download(target = target, maxConcurrentPages = 1)
                }

            assertEquals("cancelled by source", thrown.message)
            assertFalse(storage.exists(layout.chapterDir(work = work, chapter = target.chapter)))
            assertFalse(storage.exists(layout.tempDir(work = work, chapter = target.chapter)))
            assertFalse(storage.exists(layout.tempArchive(work = work, chapter = target.chapter)))
            assertTrue(storage.snapshotFiles().isEmpty())
        }

    @Test
    fun `non-IOException source failures become Failed with their message`() =
        runTest {
            val pages = listOf(RemoteFile(url = "https://img/1", fileName = "001.jpg"))
            val resolveFailure =
                Downloader(
                    storage = storage,
                    layout = layout,
                    indexStore = indexStore,
                    queue = queue,
                    source =
                        object : ChapterDownloadSource {
                            override fun resolve(target: DownloadTarget): ChapterContentSource? = error("resolve broke")

                            override fun load(url: String): ByteArray = byteArrayOf(1)
                        },
                )
            val loadFailure =
                Downloader(
                    storage = storage,
                    layout = layout,
                    indexStore = indexStore,
                    queue = queue,
                    source =
                        object : ChapterDownloadSource {
                            override fun resolve(target: DownloadTarget): ChapterContentSource =
                                ChapterContentSource.Manga(pages = pages)

                            override fun load(url: String): ByteArray = error("load broke")
                        },
                )

            assertEquals(DownloadOutcome.Failed("resolve broke"), resolveFailure.download(target))
            assertEquals(DownloadOutcome.Failed("load broke"), loadFailure.download(target))
        }

    private fun createDownloader(
        content: ChapterContentSource,
        loader: RemoteFileLoader,
    ): Downloader =
        Downloader(
            storage = storage,
            layout = layout,
            indexStore = indexStore,
            queue = queue,
            source =
                object : ChapterDownloadSource {
                    override fun resolve(target: DownloadTarget): ChapterContentSource = content

                    override fun load(url: String): ByteArray = loader.load(url)
                },
        )
}
