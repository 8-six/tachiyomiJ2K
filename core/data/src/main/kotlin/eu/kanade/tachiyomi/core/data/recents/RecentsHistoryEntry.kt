package eu.kanade.tachiyomi.core.data.recents

/**
 * One read chapter in the history. [chapter] is null when the source no longer lists the chapter,
 * which J2K still shows by its path.
 */
data class RecentsHistoryEntry(
    val work: RecentsWork,
    val chapterPath: String,
    val chapter: RecentsChapter?,
    val lastRead: Long,
    val readDuration: Long,
)
