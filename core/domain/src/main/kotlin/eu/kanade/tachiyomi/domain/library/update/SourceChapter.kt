package eu.kanade.tachiyomi.domain.library.update

/** One chapter as the source lists it; [path] identifies it within its work. */
data class SourceChapter(
    val path: String,
    val title: String,
    val chapterNumber: Double? = null,
    val dateUpload: Long = 0,
    val scanlator: String? = null,
)
