package eu.kanade.tachiyomi.domain.library.update

data class LibraryUpdateNewChapters(
    val work: LibraryUpdateWork,
    /** Paths of the new chapters, in the source's order. */
    val chapterPaths: List<String>,
    val chapterTitles: List<String>,
    /** The number of each chapter, in the same order: null when the source gives none. */
    val chapterNumbers: List<Double?> = emptyList(),
)
