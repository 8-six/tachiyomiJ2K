package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadQueueTest {
    private val first = testTarget(chapterPath = "/1", chapterTitle = "Chapter 1")
    private val second = testTarget(chapterPath = "/2", chapterTitle = "Chapter 2")
    private val third = testTarget(chapterPath = "/3", chapterTitle = "Chapter 3")

    @Test
    fun `enqueue preserves order and skips duplicate keys`() {
        val queue = DownloadQueue()

        val added = queue.enqueue(listOf(second, first, second))
        val again = queue.enqueue(listOf(first, third))

        assertEquals(listOf(second.key, first.key), added.map { task -> task.key })
        assertEquals(listOf(third.key), again.map { task -> task.key })
        assertEquals(
            listOf(second.key, first.key, third.key),
            queue.tasks.map { task -> task.key },
        )
        assertTrue(queue.tasks.all { task -> task.status == DownloadStatus.QUEUED })
    }

    @Test
    fun `status transitions follow mark rules`() {
        val queue = DownloadQueue()

        queue.enqueue(listOf(first))

        assertTrue(queue.mark(key = first.key, status = DownloadStatus.DOWNLOADING))
        assertFalse(queue.mark(key = first.key, status = DownloadStatus.DOWNLOADING))
        assertEquals(DownloadStatus.DOWNLOADING, queue.find(first.key)?.status)

        assertTrue(queue.mark(key = first.key, status = DownloadStatus.DOWNLOADED))
        assertEquals(DownloadStatus.DOWNLOADED, queue.find(first.key)?.status)
        assertFalse(queue.mark(key = first.key, status = DownloadStatus.QUEUED))
        assertFalse(queue.mark(key = third.key, status = DownloadStatus.DOWNLOADED))
    }

    @Test
    fun `error stores message and retry requeues`() {
        val queue = DownloadQueue()

        queue.enqueue(listOf(first, second))
        queue.mark(key = first.key, status = DownloadStatus.DOWNLOADING)

        assertTrue(queue.mark(key = first.key, status = DownloadStatus.ERROR, error = "network down"))

        assertEquals(DownloadStatus.ERROR, queue.find(first.key)?.status)
        assertEquals("network down", queue.find(first.key)?.error)
        assertFalse(queue.retry(second.key))
        assertTrue(queue.retry(first.key))
        assertEquals(DownloadStatus.QUEUED, queue.find(first.key)?.status)
        assertNull(queue.find(first.key)?.error)
    }

    @Test
    fun `pause turns downloading into queued and blocks nextQueued`() {
        val queue = DownloadQueue()

        queue.enqueue(listOf(first, second))
        queue.mark(key = first.key, status = DownloadStatus.DOWNLOADING)

        queue.pause()

        assertTrue(queue.isPaused)
        assertEquals(DownloadStatus.QUEUED, queue.find(first.key)?.status)
        assertNull(queue.nextQueued())

        queue.resume()

        assertFalse(queue.isPaused)
        assertEquals(first.key, queue.nextQueued()?.key)
    }

    @Test
    fun `resume does not requeue failed tasks`() {
        val queue = DownloadQueue()

        queue.enqueue(listOf(first, second))
        queue.mark(key = first.key, status = DownloadStatus.ERROR, error = "failed")
        queue.pause()
        queue.resume()

        assertEquals(first.key, queue.find(first.key)?.key)
        assertEquals(DownloadStatus.ERROR, queue.find(first.key)?.status)
        assertEquals(second.key, queue.nextQueued()?.key)
    }

    @Test
    fun `reorder moves listed keys and keeps the rest after them`() {
        val queue = DownloadQueue()

        queue.enqueue(listOf(first, second, third))

        queue.reorder(listOf(third.key, first.key))

        assertEquals(
            listOf(third.key, first.key, second.key),
            queue.tasks.map { task -> task.key },
        )

        queue.reorder(listOf(second.key, testTarget(chapterPath = "/missing").key))

        assertEquals(
            listOf(second.key, third.key, first.key),
            queue.tasks.map { task -> task.key },
        )
    }

    @Test
    fun `moveToFront and remove manipulate the queue`() {
        val queue = DownloadQueue()

        queue.enqueue(listOf(first, second, third))

        assertTrue(queue.moveToFront(third.key))
        assertFalse(queue.moveToFront(testTarget(chapterPath = "/missing").key))
        assertEquals(listOf(third.key, first.key, second.key), queue.tasks.map { task -> task.key })

        assertEquals(first.key, queue.remove(first.key)?.key)
        assertNull(queue.remove(first.key))
        queue.clear()
        assertTrue(queue.tasks.isEmpty())
        assertFalse(queue.hasQueued)
    }

    @Test
    fun `nextQueued skips downloaded and failed tasks`() {
        val queue = DownloadQueue()

        queue.enqueue(listOf(first, second, third))
        queue.mark(key = first.key, status = DownloadStatus.DOWNLOADED)
        queue.mark(key = second.key, status = DownloadStatus.ERROR, error = "failed")

        assertEquals(third.key, queue.nextQueued()?.key)
        assertTrue(queue.hasQueued)
    }
}
