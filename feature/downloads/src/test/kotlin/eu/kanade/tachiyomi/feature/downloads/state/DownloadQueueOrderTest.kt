package eu.kanade.tachiyomi.feature.downloads.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DownloadQueueOrderTest {
    private val one = item("1", sourceOrder = 3)
    private val two = item("2", sourceOrder = 2)
    private val ten = naruto("10", sourceOrder = 9)
    private val three = item("3", sourceOrder = 1)
    private val eleven = naruto("11", sourceOrder = 8)
    private val queue = listOf(one, two, ten, three, eleven)

    @Test
    fun `move to top puts the moved chapters first in queue order`() {
        assertEquals(
            listOf(ten, eleven, one, two, three).keys(),
            DownloadQueueOrder.moveToTop(queue, setOf(eleven.key, ten.key)),
        )
    }

    @Test
    fun `move to bottom puts the moved chapters last in queue order`() {
        assertEquals(
            listOf(two, ten, three, eleven, one).keys(),
            DownloadQueueOrder.moveToBottom(queue, setOf(one.key)),
        )
    }

    @Test
    fun `a chapter moves to the top or bottom of its source only`() {
        assertEquals(
            listOf(three, one, ten, two, eleven).keys(),
            DownloadQueueOrder.moveToTopOfSource(queue, three.key),
        )
        assertEquals(
            listOf(two, three, ten, one, eleven).keys(),
            DownloadQueueOrder.moveToBottomOfSource(queue, one.key),
        )
    }

    @Test
    fun `rearranged chapters trade places and the others stay`() {
        assertEquals(
            listOf(two, one, ten, three, eleven).keys(),
            DownloadQueueOrder.rearrange(queue, listOf(two, one, three).keys()),
        )
    }

    @Test
    fun `a rearranged chapter that left the queue is skipped`() {
        assertEquals(
            listOf(two, one).keys(),
            DownloadQueueOrder.rearrange(listOf(one, two), listOf(two, three, one).keys()),
        )
    }

    @Test
    fun `oldest first sorts each work by descending source order and keeps works in queue order`() {
        val shuffled = listOf(three, ten, one, eleven, two)

        assertEquals(
            listOf(one, two, three, ten, eleven).keys(),
            DownloadQueueOrder.sortChapters(shuffled, DownloadChapterOrder.OLDEST_FIRST),
        )
    }

    @Test
    fun `newest first sorts each work by ascending source order`() {
        assertEquals(
            listOf(three, two, one, eleven, ten).keys(),
            DownloadQueueOrder.sortChapters(queue, DownloadChapterOrder.NEWEST_FIRST),
        )
    }

    @Test
    fun `upload date newest first sorts each work by descending upload date`() {
        val uploaded =
            listOf(
                item("1", dateUpload = 300),
                item("2", dateUpload = 100),
                item("3", dateUpload = 200),
                naruto("10", dateUpload = 400),
                naruto("11", dateUpload = 500),
            )

        assertEquals(
            listOf(item("1"), item("3"), item("2"), naruto("11"), naruto("10")).keys(),
            DownloadQueueOrder.sortChapters(uploaded, DownloadChapterOrder.UPLOAD_DATE_NEWEST),
        )
    }

    @Test
    fun `upload date oldest first sorts each work by ascending upload date`() {
        val uploaded =
            listOf(
                item("1", dateUpload = 300),
                item("2", dateUpload = 100),
                item("3", dateUpload = 200),
                naruto("10", dateUpload = 400),
                naruto("11", dateUpload = 500),
            )

        assertEquals(
            listOf(item("2"), item("3"), item("1"), naruto("10"), naruto("11")).keys(),
            DownloadQueueOrder.sortChapters(uploaded, DownloadChapterOrder.UPLOAD_DATE_OLDEST),
        )
    }

    @Test
    fun `chapter number ascending sorts each work by chapter number with unnumbered chapters first`() {
        val numbered =
            listOf(
                item("1", chapterNumber = 3.0),
                item("2", chapterNumber = 1.0),
                item("3", chapterNumber = null),
                naruto("10", chapterNumber = 10.5),
                naruto("11", chapterNumber = 9.5),
            )

        assertEquals(
            listOf(item("3"), item("2"), item("1"), naruto("11"), naruto("10")).keys(),
            DownloadQueueOrder.sortChapters(numbered, DownloadChapterOrder.CHAPTER_NUMBER_ASCENDING),
        )
    }

    @Test
    fun `chapter number descending sorts each work by chapter number with unnumbered chapters last`() {
        val numbered =
            listOf(
                item("1", chapterNumber = 3.0),
                item("2", chapterNumber = 1.0),
                item("3", chapterNumber = null),
                naruto("10", chapterNumber = 10.5),
                naruto("11", chapterNumber = 9.5),
            )

        assertEquals(
            listOf(item("1"), item("2"), item("3"), naruto("10"), naruto("11")).keys(),
            DownloadQueueOrder.sortChapters(numbered, DownloadChapterOrder.CHAPTER_NUMBER_DESCENDING),
        )
    }

    private fun List<DownloadItem>.keys(): List<DownloadItemKey> = map { item -> item.key }
}
