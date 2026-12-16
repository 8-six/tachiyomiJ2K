package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadOptionsSplitterTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val work = testWork()
    private val target = testTarget(work = work)
    private val chapterDir = layout.chapterDir(work, target.chapter)
    private val tempDir = layout.tempDir(work, target.chapter)
    private val queue = DownloadQueue()

    @Test
    fun `splitter runs for numbered manga pages in sync download`() {
        val splitPaths = mutableListOf<String>()
        val downloader = createDownloader(splitPaths = splitPaths)

        val outcome = downloader.processNext()

        assertTrue(outcome is DownloadOutcome.Downloaded)
        assertEquals(listOf("${tempDir.value}/001.jpg"), splitPaths)
    }

    @Test
    fun `splitter runs for numbered manga pages in concurrent download`() =
        runTest {
            val splitPaths = mutableListOf<String>()
            val downloader = createDownloader(splitPaths = splitPaths)

            val outcome = downloader.download(target = target, maxConcurrentPages = 1)

            assertTrue(outcome is DownloadOutcome.Downloaded)
            assertEquals(listOf("${tempDir.value}/001.jpg"), splitPaths)
        }

    @Test
    fun `splitter skips files whose name is not a numbered page`() =
        runTest {
            val splitPaths = mutableListOf<String>()
            val downloader = createDownloader(splitPaths = splitPaths, fileName = "cover.jpg")

            val outcome = downloader.download(target = target, maxConcurrentPages = 1)

            assertTrue(outcome is DownloadOutcome.Downloaded)
            assertTrue(splitPaths.isEmpty())
            assertTrue(storage.exists(chapterDir.child("cover.jpg")))
            assertFalse(storage.exists(chapterDir.child("cover__001.jpg")))
        }

    private fun createDownloader(
        splitPaths: MutableList<String>,
        fileName: String = "001.jpg",
    ): Downloader {
        val source =
            object : ChapterDownloadSource {
                override fun resolve(target: DownloadTarget): ChapterContentSource =
                    ChapterContentSource.Manga(
                        pages = listOf(RemoteFile(url = "https://img/1", fileName = fileName)),
                    )

                override fun load(url: String): ByteArray = "page".encodeToByteArray()
            }

        val splitter =
            TallImageSplitter { path ->
                splitPaths += path.value
                storage.delete(path)
                storage
                    .writeBytes(
                        path.sibling(fileName.substringBeforeLast('.') + "__001.jpg"),
                        "part".encodeToByteArray(),
                    )
                true
            }

        val downloader =
            Downloader(
                storage = storage,
                layout = layout,
                indexStore = DownloadIndexStore(),
                queue = queue,
                source = source,
                options = DownloadOptions(tallImageSplitter = splitter),
            )

        downloader.enqueue(listOf(target))

        return downloader
    }
}
