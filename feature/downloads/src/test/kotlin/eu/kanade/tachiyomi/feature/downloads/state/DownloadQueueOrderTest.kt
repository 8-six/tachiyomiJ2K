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

    private fun List<DownloadItem>.keys(): List<DownloadItemKey> = map { item -> item.key }
}
