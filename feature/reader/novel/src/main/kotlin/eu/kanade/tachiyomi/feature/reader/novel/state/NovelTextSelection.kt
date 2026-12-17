package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.text.NovelSelection

/**
 * Selected text of a loaded chapter: [start] until [end] of its text. The word the long press picked stays the
 * [anchorStart]–[anchorEnd] of the selection, so dragging back over it shrinks the selection instead of losing it.
 */
data class NovelTextSelection(
    val chapterPath: String,
    val start: Int,
    val end: Int,
    val anchorStart: Int = start,
    val anchorEnd: Int = end,
) {
    companion object {
        /** The word at [offset] of [text], or null when the chapter has no text there. */
        fun wordAt(
            chapterPath: String,
            text: String,
            offset: Int,
        ): NovelTextSelection? {
            val (start, end) = NovelSelection.wordAt(text = text, offset = offset)
            val (from, to) = NovelSelection.trim(text = text, start = start, end = end)

            return if (from < to) NovelTextSelection(chapterPath = chapterPath, start = from, end = to) else null
        }
    }
}

/** The selection stretched from its anchor word to the word at [offset] of [text]. */
internal fun NovelTextSelection.extendedTo(
    text: String,
    offset: Int,
): NovelTextSelection {
    val (from, to) = NovelSelection.extend(text = text, anchor = anchorStart to anchorEnd, offset = offset)

    return copy(start = from, end = to)
}
