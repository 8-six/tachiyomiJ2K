package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlight
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightMarkdown

/** The work's highlights and notes as one Markdown document, chapters named as in the contents. */
fun NovelReaderUiState.highlightsMarkdown(): String {
    val names = tools.contents.associate { entry -> entry.chapterPath to entry.title }
    val entries =
        tools.highlights.map { record ->
            NovelHighlightMarkdown.Entry(
                highlight = record.toNovelHighlight(),
                chapterName = names[record.chapterPath] ?: record.chapterPath,
            )
        }

    return NovelHighlightMarkdown.export(title = title, entries = entries)
}

/** A file name for the export: the work's title without characters that file systems refuse. */
fun NovelReaderUiState.highlightsFileName(): String = title.replace(UNSAFE_NAME, "_").ifBlank { "highlights" } + ".md"

private val UNSAFE_NAME = Regex("""[\\/:*?"<>|]""")

private fun HighlightRecord.toNovelHighlight(): NovelHighlight =
    NovelHighlight(
        id = id,
        chapterPath = chapterPath,
        start = start,
        end = end,
        text = text,
        color = NovelHighlightColor.fromIndex(color),
        note = note,
        dateCreated = dateCreated,
    )
