package eu.kanade.tachiyomi.core.data.recents

/**
 * One read chapter in the history. [chapter] is null when the source no longer lists the chapter;
 * J2K joins history on chapters, so the screens leave such rows out.
 */
data class RecentsHistoryEntry(
    val work: RecentsWork,
    val chapterPath: String,
    val chapter: RecentsChapter?,
    val lastRead: Long,
    val readDuration: Long,
    /** The page [chapter] was left at, from 0. */
    val position: Long = 0L,
)
