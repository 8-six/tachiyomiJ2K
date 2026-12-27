package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.download.ChapterDownload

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
    val download: ChapterDownload? = null,
    /** The upload date as the user's date format writes it, or null when the source gave none. */
    val uploadDate: String? = null,
    /** The upload time in milliseconds when the row shows it as relative time, or 0. */
    val uploadedAt: Long = 0L,
    /** When the history says the chapter was last read, or 0. */
    val readAt: Long = 0L,
    /** How J2K's `chapter_name_format` names this row. */
    val naming: ChapterNaming = ChapterNaming.SOURCE,
    /** How many chapter numbers are missing between the row above and this one; 0 when the setting is off. */
    val missingBefore: Int = 0,
    /** J2K's gap below the oldest chapter in a descending list, when the source starts after chapter 1. */
    val missingAfter: Int = 0,
    /** The chapter numbers [missingBefore] counts, for the scroll bubble's range; null when 0. */
    val missingBeforeRange: ChapterRange? = null,
    /** The chapter numbers [missingAfter] counts, for the scroll bubble's range; null when 0. */
    val missingAfterRange: ChapterRange? = null,
    /** A hidden chapter, listed only while "Show hidden chapters" is on. */
    val isHidden: Boolean = false,
)
