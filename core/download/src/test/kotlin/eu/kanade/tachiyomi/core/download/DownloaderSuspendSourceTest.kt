package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloaderSuspendSourceTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val queue = DownloadQueue()
    private val work = testWork()
    private val target = testTarget(work = work)

    @Test
    fun `download uses the suspend source methods`() =
        runTest {
            var isResolveCalled = false
            var isLoadCalled = false
            val source =
                object : ChapterDownloadSource {
                    override fun resolve(target: DownloadTarget): ChapterContentSource? =
                        error("Synchronous resolve must not be used")

                    override fun load(url: String): ByteArray = error("Synchronous load must not be used")

                    override suspend fun resolveContent(target: DownloadTarget): ChapterContentSource {
                        isResolveCalled = true

                        return ChapterContentSource.Manga(
                            pages = listOf(RemoteFile(url = "https://img/1", fileName = "001.jpg")),
                        )
                    }

                    override suspend fun loadContent(
                        url: String,
                        target: DownloadTarget,
                    ): ByteArray {
                        isLoadCalled = true

                        return "page".encodeToByteArray()
                    }
                }

            val downloader =
                Downloader(
                    storage = storage,
                    layout = layout,
                    indexStore = DownloadIndexStore(),
                    queue = queue,
                    source = source,
                )

            val outcome = downloader.download(target = target)

            assertTrue(isResolveCalled)
            assertTrue(isLoadCalled)
            assertEquals(
                DownloadOutcome.Downloaded(ChapterArtifact(layout.chapterDir(work, target.chapter), false)),
                outcome,
            )
            assertEquals(
                "page",
                storage.readBytes(layout.chapterDir(work, target.chapter).child("001.jpg"))?.decodeToString(),
            )
        }
}
