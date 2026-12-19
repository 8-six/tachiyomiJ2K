package eu.kanade.tachiyomi.core.novel.text

import java.text.Normalizer
import java.util.Locale

/**
 * Search in a chapter's text that ignores case and accents ("acao" finds "Ação"). The text is folded once; each
 * folded character keeps the offset of the character it came from, so matches map back to the original text.
 */
class NovelTextSearch(
    private val text: String,
) {
    data class Match(
        val start: Int,
        val end: Int,
    )

    /** A piece of text around a match; the match is at [matchStart] until [matchEnd] of [text]. */
    data class Snippet(
        val text: String,
        val matchStart: Int,
        val matchEnd: Int,
    )

    private val folded: String
    private val origin: IntArray

    init {
        val builder = StringBuilder(text.length)
        val map = IntArray(text.length + 1)
        var size = 0

        text.forEachIndexed { index, char ->
            val piece = fold(char)

            for (foldedChar in piece) {
                if (size < map.size) {
                    builder.append(foldedChar)
                    map[size++] = index
                }
            }
        }

        folded = builder.toString()
        origin = map.copyOf(size + 1).also { it[size] = text.length }
    }

    /** Matches of [query] in reading order, at most [limit]. A blank query matches nothing. */
    fun find(
        query: String,
        limit: Int = MAX_MATCHES,
    ): List<Match> {
        val needle = foldString(query.trim())

        if (needle.isEmpty()) return emptyList()
        val matches = mutableListOf<Match>()
        var from = 0

        while (matches.size < limit) {
            val at = folded.indexOf(needle, from)

            if (at < 0) break
            val start = origin[at]
            // The end is just after the original character of the last folded one
            var end = origin[at + needle.length - 1] + 1

            // A combining accent after the last character belongs to the match
            while (end < text.length && Character.getType(text[end]) == Character.NON_SPACING_MARK.toInt()) end++
            matches += Match(start, end)
            from = at + needle.length
        }

        return matches
    }

    /** The text around [match]: up to [radius] characters on each side, cut at spaces, on one line. */
    fun snippet(
        match: Match,
        radius: Int = SNIPPET_RADIUS,
    ): Snippet {
        var from = (match.start - radius).coerceAtLeast(0)
        var to = (match.end + radius).coerceAtMost(text.length)

        if (from > 0) text.indexOf(' ', from).takeIf { it in from until match.start }?.let { from = it + 1 }
        if (to < text.length) text.lastIndexOf(' ', to).takeIf { it >= match.end }?.let { to = it }
        val prefix = if (from > 0) "…" else ""
        val suffix = if (to < text.length) "…" else ""

        fun clean(part: String) =
            part.replace(oldChar = '\n', newChar = ' ').replace(oldChar = NovelImageBlock.OBJECT, newChar = ' ')
        val before = prefix + clean(text.substring(startIndex = from, endIndex = match.start))
        val matched = clean(text.substring(startIndex = match.start, endIndex = match.end))

        return Snippet(
            text = before + matched + clean(text.substring(startIndex = match.end, endIndex = to)) + suffix,
            matchStart = before.length,
            matchEnd = before.length + matched.length,
        )
    }

    companion object {
        const val MAX_MATCHES = 500
        private const val SNIPPET_RADIUS = 40
        private const val ASCII_END = 0x80
        private val MARKS = Regex("\\p{M}+")

        /** Lower case without accents; may be longer or shorter than one character ("ß" stays, "Å" is "a"). */
        fun fold(char: Char): String =
            when {
                char.code < ASCII_END -> char.lowercaseChar().toString()
                char.isSurrogate() -> char.toString()
                else -> foldDecomposed(char)
            }

        fun foldString(text: String): String = buildString { text.forEach { append(fold(it)) } }

        private fun foldDecomposed(char: Char): String {
            val decomposed = Normalizer.normalize(char.toString(), Normalizer.Form.NFD).replace(MARKS, "")

            return decomposed.lowercase(Locale.ROOT).ifEmpty {
                if (Character.getType(char) ==
                    Character.NON_SPACING_MARK.toInt()
                ) {
                    ""
                } else {
                    char.toString()
                }
            }
        }
    }
}
