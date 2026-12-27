package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RecentsDownloadButtonRulesTest {
    @Test
    fun `each show option keeps J2K's rule for read and downloaded chapters`() {
        val shown =
            ShowRecentsDls.entries.associateWith { mode ->
                CASES.filter { (status, isRead) -> works(mode).button(path(status), isRead) != null }
            }

        assertEquals(emptyList<Pair<ChapterDownloadStatus, Boolean>>(), shown[ShowRecentsDls.None])
        assertEquals(CASES.filter { (_, isRead) -> !isRead }, shown[ShowRecentsDls.OnlyUnread])
        assertEquals(CASES.filter { (status, _) -> status != NOT_DOWNLOADED }, shown[ShowRecentsDls.OnlyDownloaded])
        assertEquals(
            CASES.filter { (status, isRead) -> !isRead || status != NOT_DOWNLOADED },
            shown[ShowRecentsDls.UnreadOrDownloaded],
        )
        assertEquals(CASES, shown[ShowRecentsDls.All])
    }

    @Test
    fun `a chapter the queue left out, such as a local one, has no button`() {
        val buttons = RecentsDownloadButtons(mode = ShowRecentsDls.All, works = mapOf(WORK to emptyMap()))

        assertNull(buttons.forWork(WORK).button(chapterPath = "/local", isRead = false))
        assertNull(buttons.forWork(WorkKey(sourceId = 0L, path = "/other")).button("/1", isRead = false))
    }

    @Test
    fun `downloading and retrying happen on tap and the rest ask in a menu first`() {
        val behavior =
            ChapterDownloadStatus.entries.associateWith { status ->
                val download = ChapterDownload(status)

                download.tapAction to download.menuActions
            }

        assertEquals(
            mapOf(
                NOT_DOWNLOADED to (ChapterDownloadAction.DOWNLOAD to emptyList()),
                ChapterDownloadStatus.QUEUED to
                    (null to listOf(ChapterDownloadAction.START_NOW, ChapterDownloadAction.CANCEL)),
                ChapterDownloadStatus.DOWNLOADING to (null to listOf(ChapterDownloadAction.CANCEL)),
                ChapterDownloadStatus.DOWNLOADED to (null to listOf(ChapterDownloadAction.DELETE)),
                ChapterDownloadStatus.ERROR to (ChapterDownloadAction.RETRY to emptyList()),
            ),
            behavior,
        )
    }

    private companion object {
        val NOT_DOWNLOADED = ChapterDownloadStatus.NOT_DOWNLOADED
        val WORK = WorkKey(sourceId = 1L, path = "/blue")
        val CASES =
            ChapterDownloadStatus.entries.flatMap { status -> listOf(status to false, status to true) }

        fun path(status: ChapterDownloadStatus): String = "/${status.name}"

        fun works(mode: ShowRecentsDls): RecentsWorkDownloads =
            RecentsWorkDownloads(
                mode = mode,
                chapters =
                    ChapterDownloadStatus.entries.associate { status ->
                        path(status) to ChapterDownload(status)
                    },
            )
    }
}
