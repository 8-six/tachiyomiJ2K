package eu.kanade.tachiyomi.source.local

import java.io.File

/** A chapter url resolved to its file. [section] is the part after # of an EPUB section url, or null. */
data class LocalChapterRef(
    val format: LocalFormat,
    val section: String?,
)

internal fun LocalRoots.resolveChapter(url: String): LocalChapterRef? {
    val whole = findFile(url)
    val file = whole ?: if ('#' in url) findFile(url.substringBeforeLast('#')) else null
    val section = if (whole == null && file != null) url.substringAfterLast('#') else null

    return file?.let(LocalFormat::detect)?.let { LocalChapterRef(it, section) }
}

// A file name can hold a #, so the whole url is tried before it is split.
private fun LocalRoots.findFile(path: String): File? =
    directories().firstNotNullOfOrNull { root -> root.resolveInside(path)?.takeIf { it.exists() } }
