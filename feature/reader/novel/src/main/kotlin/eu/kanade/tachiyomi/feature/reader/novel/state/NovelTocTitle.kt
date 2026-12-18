package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.novel.text.NovelTextBlock
import eu.kanade.tachiyomi.core.novel.text.NovelTextKind

private const val HEADING_BLOCKS = 3
private const val MAX_HEADING_LENGTH = 160
private val WHITESPACE = Regex("\\s+")

// "12", "12.5", "#3", "Section 3", "Ch. 4", "Capítulo 5:": a label that only counts.
private val NUMBERED = Regex("""^(?:\p{L}+\.?\s*)?#?\d+(?:[.,]\d+)?\s*[:.\-–—]?$""")

// A file or folder name from an archive or a site: no spaces, and a path separator or a page extension.
private val PATH_LIKE = Regex("""^\S*(?:[/\\]\S*|\.(?:x?html?|xml|txt))$""", RegexOption.IGNORE_CASE)

/**
 * How a chapter reads in the contents: [title], with the stored name it stands for under it as [supporting]. A null
 * [title] means the chapter has no usable name at all, and the contents numbers it instead.
 */
@Immutable
data class NovelTocTitle(
    val title: String?,
    val supporting: String? = null,
) {
    companion object {
        /**
         * The title of [entry]. A stored name that is a file name, a path or a link gives way to the chapter's own
         * heading, when it has been read; one that only counts ("Section 3") gets the heading above it.
         */
        fun resolve(entry: NovelTocEntry): NovelTocTitle {
            val name = entry.title.trim()
            val heading = entry.heading?.takeIf { text -> text.isNotBlank() && !text.equals(name, ignoreCase = true) }
            val isPath = name.isEmpty() || name == entry.chapterPath || PATH_LIKE.matches(name)

            return when {
                isPath -> NovelTocTitle(title = heading)
                heading == null -> NovelTocTitle(title = name)
                heading.contains(name, ignoreCase = true) -> NovelTocTitle(title = heading)
                NUMBERED.matches(name) -> NovelTocTitle(title = heading, supporting = name)
                else -> NovelTocTitle(title = name)
            }
        }
    }
}

/**
 * The heading that opens this chapter: the first heading among its first few blocks of text, on one line. Null for
 * plain text, a chapter that opens with prose, or a heading too long to be a title.
 */
internal fun NovelChapterText.leadingHeading(): String? {
    val parsed = document?.takeIf { shown -> shown.text == text } ?: return null
    val heading =
        parsed.blocks
            .asSequence()
            .filterIsInstance<NovelTextBlock>()
            .filter { block -> block.text.isNotBlank() }
            .take(HEADING_BLOCKS)
            .firstOrNull { block -> block.kind == NovelTextKind.HEADING }

    val title = heading?.run { text.replace(WHITESPACE, " ").trim() }

    return title?.takeIf { line -> line.isNotEmpty() && line.length <= MAX_HEADING_LENGTH }
}

/**
 * The contents with the headings of the loaded chapters, after a change of the window or of the contents themselves.
 * Headings stay on their entries when their chapters leave the window, so the contents keeps what was read.
 */
internal fun NovelReaderUiState.withContentsHeadings(before: NovelReaderUiState): NovelReaderUiState {
    val isChanged = chapters !== before.chapters || tools.contents !== before.tools.contents
    val headings =
        if (isChanged && tools.contents.isNotEmpty()) {
            chapters
                .mapNotNull { chapter -> chapter.leadingHeading()?.let { heading -> chapter.path to heading } }
                .toMap()
        } else {
            emptyMap()
        }

    val contents =
        if (headings.isEmpty()) {
            tools.contents
        } else {
            tools.contents.map { entry ->
                val heading = headings[entry.chapterPath]

                if (heading == null || heading == entry.heading) entry else entry.copy(heading = heading)
            }
        }

    return if (contents == tools.contents) this else withTools { copy(contents = contents) }
}
