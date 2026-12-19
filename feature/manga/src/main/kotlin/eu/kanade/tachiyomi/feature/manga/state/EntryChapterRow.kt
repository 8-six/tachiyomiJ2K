package eu.kanade.tachiyomi.feature.manga.state

/**
 * One chapter as the list shows it. [number] is the formatted chapter number, shown in place of [title] when titles
 * are hidden; [download] is null when the chapter cannot be downloaded.
 */
data class EntryChapterRow(
    val path: String,
    val title: String,
    val isRead: Boolean,
    val position: Long,
    val isBookmarked: Boolean = false,
    val bookmarkColor: Int = 0,
    val scanlator: String? = null,
    val number: String? = null,
    val download: EntryChapterDownload? = null,
    /** The upload date as the user's date format writes it, or null when the source gave none. */
    val uploadDate: String? = null,
    /** How J2K's `chapter_name_format` names this row. */
    val naming: ChapterNaming = ChapterNaming.SOURCE,
    /** How many chapter numbers are missing between the row above and this one; 0 when the setting is off. */
    val missingBefore: Int = 0,
)
