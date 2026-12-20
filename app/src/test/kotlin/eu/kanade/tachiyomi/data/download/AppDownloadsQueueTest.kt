package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadProgress
import eu.kanade.tachiyomi.core.download.DownloadQueueState
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadTask
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemKey
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDownloadsQueueTest {
    private val work =
        DownloadWork(source = DownloadSource(id = 7L, name = "MangaDex"), path = "/title/1", title = "Blue Period")

    @Test
    fun `queue tasks map to screen items in queue order`() {
        val state =
            DownloadQueueState(
                tasks =
                    listOf(
                        task(
                            path = "/c/2",
                            status = DownloadStatus.DOWNLOADING,
                            progress = DownloadProgress(downloadedFiles = 3, totalFiles = 10),
                            dateUpload = 500L,
                            chapterNumber = 2.5,
                        ),
                        task(path = "/c/1", status = DownloadStatus.ERROR, error = "Timeout"),
                        task(path = "/c/0", status = DownloadStatus.DOWNLOADED),
                    ),
                isPaused = true,
            )

        val snapshot = state.toSnapshot()

        assertTrue(snapshot.isPaused)
        assertEquals(listOf("/c/2", "/c/1", "/c/0"), snapshot.items.map { item -> item.key.chapterPath })
        assertEquals(
            listOf(DownloadItemStatus.DOWNLOADING, DownloadItemStatus.ERROR, DownloadItemStatus.DOWNLOADED),
            snapshot.items.map { item -> item.status },
        )

        val first = snapshot.items.first()

        assertEquals(DownloadItemKey(sourceId = 7L, workPath = "/title/1", chapterPath = "/c/2"), first.key)
        assertEquals("Blue Period", first.workTitle)
        assertEquals("MangaDex", first.sourceName)
        assertEquals("Chapter /c/2", first.chapterTitle)
        assertEquals(3, first.downloadedPages)
        assertEquals(10, first.totalPages)
        assertEquals(500L, first.dateUpload)
        assertEquals(2.5, first.chapterNumber ?: Double.NaN, 0.0)
        assertEquals("Timeout", snapshot.items[1].error)
    }

    @Suppress("LongParameterList") // Test factory with defaults for every task field.
    private fun task(
        path: String,
        status: DownloadStatus,
        progress: DownloadProgress = DownloadProgress(),
        error: String? = null,
        dateUpload: Long = 0L,
        chapterNumber: Double? = null,
    ): DownloadTask =
        DownloadTask(
            target =
                DownloadTarget(
                    work = work,
                    chapter =
                        DownloadChapter(
                            path = path,
                            title = "Chapter $path",
                            dateUpload = dateUpload,
                            chapterNumber = chapterNumber,
                        ),
                ),
            status = status,
            error = error,
            progress = progress,
        )
}
