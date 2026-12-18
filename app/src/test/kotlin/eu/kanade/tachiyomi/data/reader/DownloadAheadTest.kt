package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DownloadAheadTest {
    private val order =
        listOf(
            chapter("/c1"),
            chapter("/c2"),
            chapter("/c3", isRead = true),
            chapter("/c4"),
            chapter("/c5"),
            chapter("/c6"),
        )

    @Test
    fun `queues the unread chapters after the downloaded next one`() {
        val downloaded = setOf("/c1", "/c2")

        assertEquals(
            listOf("/c4", "/c5"),
            ahead(chaptersAhead = 3, downloaded = downloaded).map { chapter -> chapter.path },
        )
    }

    @Test
    fun `skips chapters already downloaded or queued`() {
        val downloaded = setOf("/c1", "/c2", "/c4")

        assertEquals(listOf("/c5"), ahead(chaptersAhead = 3, downloaded = downloaded).map { chapter -> chapter.path })
    }

    @Test
    fun `queues nothing when off, outside the library or not reading offline`() {
        val downloaded = setOf("/c1", "/c2")

        assertEquals(emptyList<Chapter>(), ahead(chaptersAhead = 0, downloaded = downloaded))
        assertEquals(emptyList<Chapter>(), ahead(chaptersAhead = 3, downloaded = downloaded, isFavorite = false))
        assertEquals(emptyList<Chapter>(), ahead(chaptersAhead = 3, downloaded = setOf("/c2")))
        assertEquals(emptyList<Chapter>(), ahead(chaptersAhead = 3, downloaded = setOf("/c1")))
    }

    @Test
    fun `queues nothing for the last chapter or an unknown one`() {
        val downloaded = order.map { chapter -> chapter.path }.toSet()

        assertEquals(emptyList<Chapter>(), ahead(chaptersAhead = 3, downloaded = downloaded, open = "/c6"))
        assertEquals(emptyList<Chapter>(), ahead(chaptersAhead = 3, downloaded = downloaded, open = "/gone"))
    }

    private fun ahead(
        chaptersAhead: Int,
        downloaded: Set<String>,
        isFavorite: Boolean = true,
        open: String = "/c1",
    ): List<Chapter> =
        downloadAheadChapters(
            readingOrder = order,
            openChapterPath = open,
            isFavorite = isFavorite,
            chaptersAhead = chaptersAhead,
            isDownloaded = { chapter -> chapter.path in downloaded },
        )

    private fun chapter(
        path: String,
        isRead: Boolean = false,
    ) = Chapter(
        path = path,
        title = path,
        sourceOrder = 0,
        position = ReadingPosition.Page(0),
        isRead = isRead,
        isBookmarked = false,
    )
}
