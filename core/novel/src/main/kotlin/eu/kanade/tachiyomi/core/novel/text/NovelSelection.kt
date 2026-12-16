package eu.kanade.tachiyomi.core.novel.text

import java.text.BreakIterator

/** Text selection in a chapter: a long press picks a word, dragging extends the selection word by word. */
object NovelSelection {
    /** The word around [offset] of [text] as start and end (exclusive); a single character when there is no word. */
    fun wordAt(
        text: String,
        offset: Int,
    ): Pair<Int, Int> {
        if (text.isEmpty()) return 0 to 0
        val at = offset.coerceIn(minimumValue = 0, maximumValue = text.lastIndex)
        val words = BreakIterator.getWordInstance().apply { setText(text) }
        val end = words.following(at).takeIf { it != BreakIterator.DONE } ?: text.length
        val start = words.previous().takeIf { it != BreakIterator.DONE } ?: 0

        return if (start < end) start to end else at to at + 1
    }

    /** The selection from the word [anchor] to the word at [offset], in either direction, without outer spaces. */
    fun extend(
        text: String,
        anchor: Pair<Int, Int>,
        offset: Int,
    ): Pair<Int, Int> {
        val word = wordAt(text, offset)

        return trim(
            text = text,
            start = minOf(a = anchor.first, b = word.first),
            end = maxOf(a = anchor.second, b = word.second),
        )
    }

    /** [start] until [end] without whitespace at either end. */
    fun trim(
        text: String,
        start: Int,
        end: Int,
    ): Pair<Int, Int> {
        var from = start.coerceIn(minimumValue = 0, maximumValue = text.length)
        var to = end.coerceIn(minimumValue = from, maximumValue = text.length)

        while (from < to && text[from].isWhitespace()) from++
        while (to > from && text[to - 1].isWhitespace()) to--
        return from to to
    }
}
