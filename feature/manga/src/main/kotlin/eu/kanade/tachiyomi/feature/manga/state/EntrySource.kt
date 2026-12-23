package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings

/**
 * What the screen is built from: the stored work and chapters, its own settings, the global defaults and the header.
 */
data class EntrySource(
    val entry: WorkChapters,
    /** When each chapter was last read, by path, for the chapter menu's J2K "Read" line. */
    val readTimes: Map<String, Long> = emptyMap(),
    /** The user's edited title, shown in place of the source one. */
    val title: String? = null,
    val chapterFlags: Int = 0,
    val scanlators: ScanlatorSettings = ScanlatorSettings(),
    val defaults: ChapterListSettings = ChapterListSettings(),
    val isSmartMergeGlobal: Boolean = true,
    /** J2K's `app_date_format` pattern; empty follows the system's short date. */
    val dateFormat: String = "",
    /** J2K's `auto_reread`: 0 disabled, 1 ask, 2 reset automatically. */
    val autoReread: Int = 0,
    /** J2K's `chapter_name_format`: 0 the source's names, 1 number and title, 2 the same unless a title is missing. */
    val nameFormat: Int = 0,
    /** J2K's `show_chapter_missing_warnings`: mark the gaps in the chapter numbers. */
    val isMissingShown: Boolean = false,
    /** J2K's `show_hidden_chapters`: hidden chapters stay in the list, marked as hidden. */
    val isHiddenShown: Boolean = false,
    val header: EntryHeader = EntryHeader(),
)
