package eu.kanade.tachiyomi.core.ui.markup

import org.jsoup.Jsoup

/**
 * Turns marked up text into [MarkupText]. Sources and GitHub send HTML, Markdown (which J2K renders with Markwon),
 * a mix of both or plain text; all of it becomes text with its styles and links kept aside.
 */
object MarkupParser {
    private val BARE_URL = Regex("""https?://[^\s<>"')\]]+""")
    private const val TRAILING_PUNCTUATION = ".,;:!?"

    /** [withImages] is J2K's `render_description_images`: without it pictures are left out. */
    fun parse(
        raw: String?,
        withImages: Boolean,
    ): MarkupText {
        if (raw.isNullOrBlank()) return MarkupText()

        val html = MarkupHtml()

        Jsoup.parseBodyFragment(MarkupMarkdown().toHtml(raw)).body().traverse(html)

        val tidy = TidyText(html.text)
        val named =
            html.links.mapNotNull { link ->
                tidy.move(start = link.start, end = link.end)?.let { (start, end) ->
                    link.copy(start = start, end = end)
                }
            }

        return MarkupText(
            text = tidy.text,
            styles =
                html.styles.mapNotNull { style ->
                    tidy.move(start = style.start, end = style.end)?.let { (start, end) ->
                        style.copy(start = start, end = end)
                    }
                },
            links = named + bareLinks(text = tidy.text, named = named),
            images = if (withImages) html.images.distinct() else emptyList(),
        )
    }

    private fun bareLinks(
        text: String,
        named: List<MarkupLink>,
    ): List<MarkupLink> {
        val free = mutableListOf<MarkupLink>()

        BARE_URL.findAll(text).forEach { match ->
            val url = match.value.trimEnd { char -> char in TRAILING_PUNCTUATION }
            val link = MarkupLink(start = match.range.first, end = match.range.first + url.length, url = url)

            if (named.none { other -> link.overlaps(other) }) free += link
        }

        return free
    }

    private fun MarkupLink.overlaps(other: MarkupLink): Boolean = start < other.end && end > other.start

    /** [raw] without spaces at the line ends, more than one blank line in a row or anything around it. */
    private class TidyText(
        raw: CharSequence,
    ) {
        // The new place of every character, and of the end.
        private val places = IntArray(raw.length + 1)
        val text: String

        init {
            val kept = StringBuilder()
            val last = raw.trimEnd().length

            raw.forEachIndexed { index, char ->
                places[index] = kept.length

                if (index < last && isKept(kept, char)) {
                    if (char == '\n') trimLineEnd(kept, places, index)
                    kept.append(char)
                }
            }

            places[raw.length] = kept.length
            text = kept.toString()
        }

        fun move(
            start: Int,
            end: Int,
        ): Pair<Int, Int>? = (places[start] to places[end]).takeIf { (from, to) -> from < to }

        private fun isKept(
            kept: StringBuilder,
            char: Char,
        ): Boolean {
            if (kept.isEmpty()) return !char.isWhitespace()

            return char != '\n' || !kept.trimEnd(' ', '\t').endsWith("\n\n")
        }

        private fun trimLineEnd(
            kept: StringBuilder,
            places: IntArray,
            index: Int,
        ) {
            kept.setLength(kept.trimEnd(' ', '\t').length)

            var before = index

            while (before >= 0 && places[before] > kept.length) places[before--] = kept.length
        }
    }
}
