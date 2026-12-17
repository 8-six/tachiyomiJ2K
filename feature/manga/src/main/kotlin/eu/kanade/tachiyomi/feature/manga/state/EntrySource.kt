package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings

/** What the list is built from: the stored work and chapters, its own settings and the global defaults. */
data class EntrySource(
    val entry: WorkChapters,
    /** The user's edited title, shown in place of the source one. */
    val title: String? = null,
    val chapterFlags: Int = 0,
    val scanlators: ScanlatorSettings = ScanlatorSettings(),
    val defaults: ChapterListSettings = ChapterListSettings(),
    val isSmartMergeGlobal: Boolean = true,
)
