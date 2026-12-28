package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The one button of a row that stands for several chapters. */
class RecentsWorkDownloadsTest {
    private val ofDay = itemChapters(1..3)

    @Test
    fun `it shows what is left to do, and downloaded only once every chapter is`() {
        assertEquals(DOWNLOADED, downloads(DOWNLOADED, DOWNLOADED, DOWNLOADED).button(ofDay)?.status)
        assertEquals(NOT_DOWNLOADED, downloads(DOWNLOADED, NOT_DOWNLOADED, DOWNLOADED).button(ofDay)?.status)
        assertEquals(ERROR, downloads(ERROR, NOT_DOWNLOADED, DOWNLOADED).button(ofDay)?.status)
        assertEquals(QUEUED, downloads(ERROR, QUEUED, DOWNLOADED).button(ofDay)?.status)
        assertNull(RecentsWorkDownloads(mode = ShowRecentsDls.All).button(ofDay))
    }

    @Test
    fun `its progress is the share of all that was asked for`() {
        val downloads =
            RecentsWorkDownloads(
                mode = ShowRecentsDls.All,
                chapters =
                    mapOf(
                        "/1" to ChapterDownload(DOWNLOADED),
                        "/2" to ChapterDownload(ChapterDownloadStatus.DOWNLOADING, 0.5f),
                        "/3" to ChapterDownload(NOT_DOWNLOADED),
                    ),
            )

        assertEquals(ChapterDownload(ChapterDownloadStatus.DOWNLOADING, 0.75f), downloads.button(ofDay))
    }

    @Test
    fun `an action reaches only the chapters that take it, in reading order`() {
        val downloads = downloads(NOT_DOWNLOADED, ERROR, NOT_DOWNLOADED)

        assertEquals(
            listOf(
                "/1" to ChapterDownloadAction.DOWNLOAD,
                "/2" to ChapterDownloadAction.RETRY,
                "/3" to ChapterDownloadAction.DOWNLOAD,
            ),
            downloads.asked(ChapterDownloadAction.DOWNLOAD),
        )
        assertEquals(
            listOf("/3" to ChapterDownloadAction.DELETE),
            downloads(NOT_DOWNLOADED, QUEUED, DOWNLOADED).asked(ChapterDownloadAction.DELETE),
        )
    }

    @Test
    fun `starting now asks for the first to read last, as each goes to the front`() {
        assertEquals(
            listOf("/3", "/2", "/1"),
            downloads(QUEUED, QUEUED, QUEUED).asked(ChapterDownloadAction.START_NOW).map { (path, _) -> path },
        )
    }

    @Test
    fun `a swipe downloads only while there is something left to download`() {
        assertTrue(downloads(DOWNLOADED, DOWNLOADED, ERROR).canDownload(ofDay))
        assertFalse(downloads(DOWNLOADED, DOWNLOADED, QUEUED).canDownload(ofDay))
        assertFalse(RecentsWorkDownloads(mode = ShowRecentsDls.All).canDownload(ofDay))
    }

    private fun RecentsWorkDownloads.asked(action: ChapterDownloadAction) =
        requests(work = WorkKey(sourceId = 1L, path = "/blue"), chapters = ofDay, action = action)
            .map { request -> request.chapter.chapterPath to request.action }

    // The states of chapters 1, 2 and 3.
    private fun downloads(vararg statuses: ChapterDownloadStatus): RecentsWorkDownloads =
        RecentsWorkDownloads(
            mode = ShowRecentsDls.All,
            chapters =
                statuses
                    .mapIndexed { index, status -> "/${index + 1}" to ChapterDownload(status) }
                    .toMap(),
        )

    private companion object {
        val NOT_DOWNLOADED = ChapterDownloadStatus.NOT_DOWNLOADED
        val QUEUED = ChapterDownloadStatus.QUEUED
        val DOWNLOADED = ChapterDownloadStatus.DOWNLOADED
        val ERROR = ChapterDownloadStatus.ERROR
    }
}
