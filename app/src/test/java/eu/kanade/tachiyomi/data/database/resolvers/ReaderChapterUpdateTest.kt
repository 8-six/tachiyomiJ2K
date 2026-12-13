package eu.kanade.tachiyomi.data.database.resolvers

import eu.kanade.tachiyomi.data.database.models.ChapterImpl
import eu.kanade.tachiyomi.data.database.tables.ChapterTable
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderChapterUpdateTest {
    @Test
    fun `resetting color preserves a newer bookmark`() {
        val stored = mutableMapOf<String, Any>(ChapterTable.COL_BOOKMARK to true, ChapterTable.COL_BOOKMARK_COLOR to 42)
        val stale =
            ChapterImpl().apply {
                bookmark = false
                bookmark_color = 0
            }

        stored.putAll(ReaderChapterUpdate.bookmarkColor(stale))

        assertEquals(true, stored[ChapterTable.COL_BOOKMARK])
        assertEquals(0, stored[ChapterTable.COL_BOOKMARK_COLOR])
    }

    @Test
    fun `stale progress preserves bookmark color and blacklist`() {
        val stored =
            mutableMapOf<String, Any>(
                ChapterTable.COL_BOOKMARK to true,
                ChapterTable.COL_BOOKMARK_COLOR to 42,
                ChapterTable.COL_BLACKLISTED to true,
            )
        val stale =
            ChapterImpl().apply {
                read = true
                last_page_read = 5
                pages_left = 2
            }

        stored.putAll(ReaderChapterUpdate.progress(stale))

        assertEquals(true, stored[ChapterTable.COL_BOOKMARK])
        assertEquals(42, stored[ChapterTable.COL_BOOKMARK_COLOR])
        assertEquals(true, stored[ChapterTable.COL_BLACKLISTED])
        assertEquals(5, stored[ChapterTable.COL_LAST_PAGE_READ])
        assertEquals(2, stored[ChapterTable.COL_PAGES_LEFT])
    }

    @Test
    fun `stale bookmark updates preserve reading progress and blacklist`() {
        val stored =
            mutableMapOf<String, Any>(
                ChapterTable.COL_READ to true,
                ChapterTable.COL_LAST_PAGE_READ to 5,
                ChapterTable.COL_PAGES_LEFT to 2,
                ChapterTable.COL_BLACKLISTED to true,
            )
        val stale =
            ChapterImpl().apply {
                bookmark = true
                bookmark_color = 42
            }
        val update = ReaderChapterUpdate.bookmarkColor(stale)
        stale.bookmark_color = 0

        stored.putAll(update)
        stored.putAll(ReaderChapterUpdate.bookmark(stale))

        assertEquals(true, stored[ChapterTable.COL_READ])
        assertEquals(5, stored[ChapterTable.COL_LAST_PAGE_READ])
        assertEquals(2, stored[ChapterTable.COL_PAGES_LEFT])
        assertEquals(true, stored[ChapterTable.COL_BLACKLISTED])
        assertEquals(true, stored[ChapterTable.COL_BOOKMARK])
        assertEquals(42, stored[ChapterTable.COL_BOOKMARK_COLOR])
    }
}
