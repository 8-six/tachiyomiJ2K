package eu.kanade.tachiyomi.source.local

import java.io.File

/** A chapter url resolved to its file. [section] is the part after # of an EPUB section url, or null. */
data class LocalChapterRef(
    val format: LocalFormat,
    val section: String?,
)

internal fun LocalRoots.resolveChapter(url: String): LocalChapterRef? {
    val whole = findFile(url)

    return if (whole != null) {
        LocalFormat.detect(whole)?.let { LocalChapterRef(it, section = null) }
    } else {
        resolveSection(url)
    }
}

// Both a file name and a section path can hold a #, so each # is tried as the split, leftmost first.
private fun LocalRoots.resolveSection(url: String): LocalChapterRef? =
    url.indices.filter { url[it] == SECTION_SEPARATOR }.firstNotNullOfOrNull { index ->
        val book = findFile(url.substring(startIndex = 0, endIndex = index))?.let(LocalFormat::detect)

        (book as? LocalFormat.Epub)?.let { LocalChapterRef(it, url.substring(index + 1)) }
    }

private fun LocalRoots.findFile(path: String): File? =
    directories().firstNotNullOfOrNull { root -> root.resolveInside(path)?.takeIf { it.exists() } }
