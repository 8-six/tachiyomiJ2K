package eu.kanade.tachiyomi.ui.reader.novel

import eu.kanade.tachiyomi.data.database.models.Category
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.ContentType
import eu.kanade.tachiyomi.data.database.models.ofType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun `categories are split by content type`() {
        val manga = Category.create("Action")
        val novel = Category.create("Xianxia").also { it.contentType = ContentType.NOVEL }
        assertEquals(listOf(manga), listOf(manga, novel).ofType(ContentType.MANGA))
        assertEquals(listOf(novel), listOf(manga, novel).ofType(ContentType.NOVEL))
    }
}
