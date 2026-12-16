package eu.kanade.tachiyomi.core.novel.epub

/** A section of a local EPUB book listed as a chapter. [volume] is the book title when the entry has several books. */
data class LocalEpubChapter(
    val url: String,
    val name: String,
    val volume: String?,
    val number: Int,
    val dateModified: Long,
)
