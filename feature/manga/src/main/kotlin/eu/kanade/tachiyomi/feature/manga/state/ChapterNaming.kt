package eu.kanade.tachiyomi.feature.manga.state

/** How a chapter row names itself, after J2K's `chapter_name_format`. */
enum class ChapterNaming {
    /** The title as the source wrote it. */
    SOURCE,

    /** "Chapter 3: Title". */
    NUMBER_AND_TITLE,

    /** "Chapter 3" alone. */
    NUMBER_ONLY,
}
