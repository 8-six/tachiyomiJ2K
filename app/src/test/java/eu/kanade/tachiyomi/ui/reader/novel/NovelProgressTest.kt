package eu.kanade.tachiyomi.ui.reader.novel

import eu.kanade.tachiyomi.data.database.models.Category
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.ContentType
import eu.kanade.tachiyomi.data.database.models.ofType
import eu.kanade.tachiyomi.novel.text.NovelChapterParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX: novel support, phase 7
class NovelProgressTest {
    @Test
    fun `percent left is stored between 1 and 100`() {
        assertEquals(100, NovelProgress.percentLeft(0, 1000))
        assertEquals(75, NovelProgress.percentLeft(250, 1000))
        assertEquals(1, NovelProgress.percentLeft(1000, 1000))
        assertEquals(1, NovelProgress.percentLeft(5000, 1000))
        assertEquals(100, NovelProgress.percentLeft(10, 0))
    }

    @Test
    fun `percent read only for a started unread chapter`() {
        val chapter = Chapter.create().apply { last_page_read = 250 }
        chapter.pages_left = NovelProgress.percentLeft(250, 1000)
        assertEquals(25, NovelProgress.percentRead(chapter))
        // Saved before percentages were stored
        assertEquals(0, NovelProgress.percentRead(Chapter.create().apply { last_page_read = 40 }))
        assertNull(NovelProgress.percentRead(Chapter.create()))
        assertNull(
            NovelProgress.percentRead(
                Chapter.create().apply {
                    last_page_read = 40
                    read = true
                },
            ),
        )
    }

    @Test
    fun `snapshots preserve offsets and completion without mutating the chapter`() {
        val document = NovelChapterParser.parse("<p>Read&nbsp;&nbsp;this chapter.</p>")
        val chapter = Chapter.create().apply { last_page_read = 1 }
        val before = NovelProgress.Snapshot.of(chapter)
        val offset = document.text.indexOf("this")
        val reading = NovelProgress.snapshot(before, document, offset, finished = false)
        assertEquals("Read ".length, reading.storedOffset)
        assertEquals(offset, document.resolve(reading.location!!))
        assertEquals(1, chapter.last_page_read)
        val done = NovelProgress.snapshot(reading, document, offset, finished = true)
        assertTrue(done.read)
        assertEquals(1, done.percentLeft)
        assertEquals(document.length, done.location!!.offset)
        assertEquals(done, NovelProgress.snapshot(done, document, 1, finished = false))
        assertFalse(chapter.read)
    }

    @Test
    fun `short chapters finish only on exit or advance and seeks do not finish`() {
        assertFalse(NovelProgress.completes(true, short = true, advanced = false, leaving = false, sought = false))
        assertTrue(NovelProgress.completes(true, short = true, advanced = false, leaving = true, sought = false))
        assertTrue(NovelProgress.completes(true, short = false, advanced = true, leaving = false, sought = false))
        assertFalse(NovelProgress.completes(true, short = false, advanced = true, leaving = true, sought = true))
        assertFalse(NovelProgress.completes(false, short = false, advanced = true, leaving = true, sought = false))
    }

    @Test
    fun `categories are split by content type`() {
        val manga = Category.create("Action")
        val novel = Category.create("Xianxia").also { it.contentType = ContentType.NOVEL }
        assertEquals(listOf(manga), listOf(manga, novel).ofType(ContentType.MANGA))
        assertEquals(listOf(novel), listOf(manga, novel).ofType(ContentType.NOVEL))
    }
}
