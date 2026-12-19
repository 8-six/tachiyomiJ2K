package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.document.LinkTarget
import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder

private const val SECTION_SEPARATOR = '#'
private const val PARENT = ".."

/**
 * The chapter of [chapterPaths] that a link of the chapter at [fromChapterPath] opens, or null for a link out of the
 * book. A relative link resolves against the EPUB section after a `#` of a local book's chapter path, as the local
 * source writes those paths, or against the chapter path itself as a site path. A web link opens a chapter whose path
 * is that address, or its path on the site. Fragment links stay with the anchor lookup of the loaded chapters.
 */
fun linkDestination(
    fromChapterPath: String,
    target: LinkTarget,
    chapterPaths: Collection<String>,
): NovelLinkDestination? {
    val known = chapterPaths.toSet()

    return when (target) {
        is LinkTarget.Anchor -> null
        is LinkTarget.Relative -> relativeDestination(fromChapterPath, target.href, known)
        is LinkTarget.External -> webDestination(target.url, known)
    }
}

private fun relativeDestination(
    fromChapterPath: String,
    href: String,
    known: Set<String>,
): NovelLinkDestination? {
    val path = href.substringBefore('#').substringBefore('?')
    val anchor = href.substringAfter(delimiter = '#', missingDelimiterValue = "").ifEmpty { null }

    // A file name and a section can both hold a #, so every # is tried as the split, as the local source does.
    val sections =
        fromChapterPath.indices
            .asSequence()
            .filter { index -> fromChapterPath[index] == SECTION_SEPARATOR }
            .mapNotNull { index ->
                val book = fromChapterPath.substring(startIndex = 0, endIndex = index)
                val section = fromChapterPath.substring(index + 1)

                joinedPath(directory = section.substringBeforeLast('/', ""), relative = path)
                    ?.let { resolved -> "$book$SECTION_SEPARATOR$resolved" }
            }

    val sitePath =
        joinedPath(directory = fromChapterPath.substringBeforeLast('/', ""), relative = path)?.let { resolved ->
            if (fromChapterPath.startsWith('/')) "/$resolved" else resolved
        }

    return (sections + listOfNotNull(sitePath))
        .firstOrNull { candidate -> candidate in known }
        ?.let { chapterPath -> NovelLinkDestination(chapterPath = chapterPath, anchor = anchor) }
}

@Suppress("SwallowedException") // A malformed address is a link out of the book, which the reader asks about.
private fun webDestination(
    url: String,
    known: Set<String>,
): NovelLinkDestination? {
    val uri =
        try {
            URI(url)
        } catch (error: URISyntaxException) {
            return null
        }

    val anchor = uri.rawFragment?.ifEmpty { null }
    val whole = url.substringBefore('#')
    val sitePath = uri.rawPath.orEmpty() + uri.rawQuery?.let { query -> "?$query" }.orEmpty()
    val candidates = listOf(whole, whole.trimEnd('/'), sitePath, sitePath.trimEnd('/')).filter(String::isNotEmpty)

    return candidates
        .firstOrNull { candidate -> candidate in known }
        ?.let { chapterPath -> NovelLinkDestination(chapterPath = chapterPath, anchor = anchor) }
}

// Decodes [relative] once and joins it to [directory]; null when it is empty or climbs above the root.
@Suppress("SwallowedException") // A malformed escape is not a document the book can have.
private fun joinedPath(
    directory: String,
    relative: String,
): String? {
    val decoded =
        try {
            URLDecoder.decode(relative.replace(oldValue = "+", newValue = "%2B"), Charsets.UTF_8.name())
        } catch (error: IllegalArgumentException) {
            return null
        }

    val start = if (decoded.startsWith('/')) emptyList() else directory.split('/').filter(String::isNotEmpty)
    val joined = start.toMutableList()
    var isOutside = false

    for (segment in decoded.split('/')) {
        when (segment) {
            "", "." -> Unit
            PARENT -> if (joined.isEmpty()) isOutside = true else joined.removeAt(joined.lastIndex)
            else -> joined += segment
        }
    }

    return joined.joinToString("/").takeIf { path -> !isOutside && path.isNotEmpty() && decoded.isNotEmpty() }
}
