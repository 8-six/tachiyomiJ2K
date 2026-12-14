@file:Suppress("DEPRECATION") // Tests cover legacy page fields kept for the extension ABI.

package eu.kanade.tachiyomi.source.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PageTest {
    @Test
    fun `primary constructor defaults url image and music`() {
        val page = Page()

        assertEquals("", page.url)
        assertNull(page.imageUrl)
        assertNull(page.musicKey)
        assertEquals(0, page.index)
        assertEquals(1, page.number)
    }

    @Test
    fun `primary constructor stores the new fields`() {
        val page = Page(url = "https://example.org/p1", imageUrl = "https://example.org/i1.jpg", musicKey = "track-1")

        assertEquals("https://example.org/p1", page.url)
        assertEquals("https://example.org/i1.jpg", page.imageUrl)
        assertEquals("track-1", page.musicKey)
    }

    @Test
    fun `legacy constructor keeps index and uri`() {
        @Suppress("DEPRECATION")
        val page = Page(index = 4, url = "/p5", imageUrl = "https://example.org/i5.jpg")

        @Suppress("DEPRECATION")
        assertEquals(4, page.index)
        @Suppress("DEPRECATION")
        assertNull(page.uri)
        assertEquals(5, page.number)
        assertEquals("/p5", page.url)
    }

    @Test
    fun `update reports progress from bytes and content length`() {
        val page = Page()

        page.update(bytesRead = 50, contentLength = 100, done = false)
        assertEquals(50, page.progress)
        assertEquals(50, page.progressFlow.value)
        page.update(bytesRead = 100, contentLength = 0, done = true)
        assertEquals(-1, page.progress)
    }

    @Test
    fun `status changes through the flow`() {
        val page = Page()

        assertEquals(Page.State.QUEUE, page.status)
        assertEquals(Page.State.QUEUE, page.statusFlow.value)
        page.status = Page.State.READY
        assertEquals(Page.State.READY, page.statusFlow.value)
    }
}
