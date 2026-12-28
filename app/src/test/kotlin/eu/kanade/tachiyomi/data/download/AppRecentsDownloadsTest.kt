package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadProgress
import eu.kanade.tachiyomi.core.download.DownloadQueueState
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadTask
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.feature.recents.state.RecentsQueue
import eu.kanade.tachiyomi.feature.recents.state.RecentsQueueHold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppRecentsDownloadsTest {
    private val work =
        DownloadWork(source = DownloadSource(id = 7L, name = "MangaDex"), path = "/title/1", title = "Blue Period")
    private val downloading =
        DownloadQueueState(
            tasks =
                listOf(
                    task(path = "/1", status = DownloadStatus.DOWNLOADED),
                    task(path = "/2", status = DownloadStatus.ERROR),
                    task(path = "/3", status = DownloadStatus.QUEUED),
                    task(
                        path = "/4",
                        status = DownloadStatus.DOWNLOADING,
                        progress = DownloadProgress(downloadedFiles = 3, totalFiles = 6),
                    ),
                ),
        )

    @Test
    fun `the strip names the chapter that downloads, after those that ended`() {
        val queue =
            RecentsQueue(
                workTitle = "Blue Period",
                chapterTitle = "Chapter /4",
                position = 3,
                total = 4,
                progress = 0.5f,
            )

        assertEquals(queue, downloading.toRecentsQueue(isWaitingForWifi = false))
    }

    @Test
    fun `it says why the queue stands still, a pause before the network`() {
        val paused = downloading.copy(isPaused = true)

        assertEquals(RecentsQueueHold.PAUSED, paused.toRecentsQueue(isWaitingForWifi = true)?.hold)
        assertEquals(RecentsQueueHold.WAITING_FOR_WIFI, downloading.toRecentsQueue(isWaitingForWifi = true)?.hold)
    }

    @Test
    fun `there is no strip once nothing waits`() {
        val ended = downloading.copy(tasks = downloading.tasks.take(2))

        assertNull(ended.toRecentsQueue(isWaitingForWifi = false))
        assertNull(DownloadQueueState().toRecentsQueue(isWaitingForWifi = false))
    }

    private fun task(
        path: String,
        status: DownloadStatus,
        progress: DownloadProgress = DownloadProgress(),
    ): DownloadTask =
        DownloadTask(
            target = DownloadTarget(work = work, chapter = DownloadChapter(path = path, title = "Chapter $path")),
            status = status,
            progress = progress,
        )
}
