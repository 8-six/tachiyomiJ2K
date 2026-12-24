package eu.kanade.tachiyomi.domain.library.update

/** What a source says about a work in one answer; [chapters] as in [LibraryUpdateSource.chapters]. */
data class SourceWorkUpdate(
    val details: SourceWorkDetails,
    val chapters: List<SourceChapter>,
)
