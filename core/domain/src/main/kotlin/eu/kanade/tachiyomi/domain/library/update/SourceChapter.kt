package eu.kanade.tachiyomi.domain.library.update

/**
 * One chapter as the source lists it; [path] identifies it within its work. [memo] is the JSON object the extension
 * keeps with the chapter and expects back when it is opened.
 */
data class SourceChapter(
    val path: String,
    val title: String,
    val chapterNumber: Double? = null,
    val dateUpload: Long = 0,
    val scanlator: String? = null,
    val memo: String = "{}",
)
