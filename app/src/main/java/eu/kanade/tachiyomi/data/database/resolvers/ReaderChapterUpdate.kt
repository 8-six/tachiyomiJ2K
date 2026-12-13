package eu.kanade.tachiyomi.data.database.resolvers

import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.tables.ChapterTable

/** Immutable snapshots of the fields owned by each reader action. */
internal object ReaderChapterUpdate {
    fun progress(chapter: Chapter): Map<String, Any> =
        mapOf(
            ChapterTable.COL_READ to chapter.read,
            ChapterTable.COL_LAST_PAGE_READ to chapter.last_page_read,
            ChapterTable.COL_PAGES_LEFT to chapter.pages_left,
        )

    fun bookmark(chapter: Chapter): Map<String, Any> = mapOf(ChapterTable.COL_BOOKMARK to chapter.bookmark)

    fun bookmarkColor(chapter: Chapter): Map<String, Any> =
        if (chapter.bookmark_color == 0) {
            mapOf(ChapterTable.COL_BOOKMARK_COLOR to 0)
        } else {
            mapOf(
                ChapterTable.COL_BOOKMARK to true,
                ChapterTable.COL_BOOKMARK_COLOR to chapter.bookmark_color,
            )
        }
}
