package eu.kanade.tachiyomi.feature.manga.state

/** What a source needs to build a chapter's address; some build it from the number. */
data class EntryLinkChapter(
    val path: String,
    val title: String,
    val chapterNumber: Double?,
)
