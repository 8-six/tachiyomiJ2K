package eu.kanade.tachiyomi.core.ui.markup

import org.jsoup.parser.Tag

private const val HOLD_START = '\uE000'
private const val HOLD_END = '\uE001'

// Ends a line whose tag breaks it already, so its own line feed is not another break.
private const val LINE_DONE = '\uE002'
private const val STRONG = "strong"
private const val ESCAPED_TAG = "&lt;"

/**
 * Writes Markdown as HTML, so one reader handles both and a source may mix them. It knows what
 * descriptions use: headings, lists, quotes, rules, emphasis, strike, code, links and pictures. Tables and reference
 * links stay as they are written.
 */
internal class MarkupMarkdown {
    // Tags, addresses and code are set aside while the emphasis is read: an address may hold any of its marks.
    private val held = mutableListOf<String>()

    fun toHtml(raw: String): String {
        val lines = raw.replace(oldValue = "\r\n", newValue = "\n")
        val linked = AUTO_LINK.replace(input = lines) { match -> match.groupValues[1] }
        val opened = ESCAPED_OPEN.replace(input = linked, replacement = ESCAPED_TAG)
        val text = namesAsText(ESCAPED_CLOSE.replace(input = opened, replacement = "&gt;"))
        val isHtml = HTML_TAG.containsMatchIn(text)
        val hasOwnBreaks = HTML_BREAK.containsMatchIn(text)

        val inline = holdInline(if (isHtml) text else text.replace(oldValue = "<", newValue = ESCAPED_TAG))
        val blocks = if (hasOwnBreaks) inline else inline.lines().joinToString(separator = "\n", transform = ::block)
        val marked = emphasis(blocks)

        // Where the source breaks its lines with tags, a line feed is only a space; a blank line still parts text.
        val broken =
            if (hasOwnBreaks) {
                PARAGRAPH_BREAK.replace(input = marked, replacement = "<p></p>")
            } else {
                marked
                    .replace(oldValue = "$LINE_DONE\n", newValue = "")
                    .replace(oldValue = "\n", newValue = "<br>")
                    .replace(oldValue = "$LINE_DONE", newValue = "")
            }

        return release(broken)
    }

    // "<Name>" is what the author wrote, not a tag, unless HTML knows it or something closes it.
    private fun namesAsText(text: String): String =
        OPEN_NAME.replace(input = text) { match ->
            val name = match.groupValues[1]
            val isTag = Tag.isKnownTag(name.lowercase()) || text.contains(other = "</$name", ignoreCase = true)

            if (isTag) match.value else ESCAPED_TAG + name
        }

    private fun holdInline(text: String): String {
        val code =
            CODE.replace(input = text) { match ->
                val content = match.groupValues[1].replace(oldValue = "<", newValue = ESCAPED_TAG)

                hold("<code>$content</code>")
            }

        val escaped = ESCAPE.replace(input = code) { match -> hold("&#${match.groupValues[1].first().code};") }
        val pictures = IMAGE.replace(input = escaped) { match -> hold("""<img src="${address(match)}">""") }
        val links =
            LINK.replace(input = pictures) { match ->
                hold("""<a href="${address(match)}">""") + match.groupValues[1] + hold("</a>")
            }

        val tags = HTML_TAG.replace(input = links) { match -> hold(match.value) }

        return BARE_ADDRESS.replace(input = tags) { match -> hold(match.value) }
    }

    private fun address(match: MatchResult): String =
        match.groupValues.last().replace(oldValue = "\"", newValue = "&quot;")

    private fun block(line: String): String {
        val heading = HEADING.matchEntire(line)
        val item = ITEM.matchEntire(line)
        val quote = QUOTE.matchEntire(line)

        return when {
            RULE.matches(line) -> hold("<hr>") + LINE_DONE
            heading != null -> hold("<h3>") + heading.groupValues[1] + hold("</h3>")
            item != null -> hold("<li>") + item.groupValues[1] + hold("</li>") + LINE_DONE
            quote != null -> hold("<em>") + quote.groupValues[1] + hold("</em>")
            else -> line
        }
    }

    private fun emphasis(text: String): String =
        EMPHASIS.fold(text) { marked, (pattern, tags) ->
            pattern.replace(input = marked) { match ->
                val open = tags.joinToString(separator = "") { tag -> "<$tag>" }
                val close = tags.asReversed().joinToString(separator = "") { tag -> "</$tag>" }

                hold(open) + match.groupValues[1] + hold(close)
            }
        }

    private fun hold(html: String): String {
        held += html

        return "$HOLD_START${held.lastIndex}$HOLD_END"
    }

    // What is held may itself hold something, such as an escaped mark inside a link's address.
    private fun release(text: String): String =
        HELD.replace(input = text) { match -> release(held.getOrElse(match.groupValues[1].toInt()) { "" }) }

    // Every bracket and brace is escaped: Android's regular expressions reject some that the JVM accepts.
    private companion object {
        val HELD = Regex("$HOLD_START(\\d+)$HOLD_END")
        val AUTO_LINK = Regex("""<(https?://[^>\s]+)>""")
        val ESCAPED_OPEN = Regex("""\\(?:<|&lt;)""")
        val ESCAPED_CLOSE = Regex("""\\&gt;""")
        val OPEN_NAME = Regex("""<([a-zA-Z][a-zA-Z0-9]*)""")
        val HTML_TAG = Regex("""</?[a-zA-Z][a-zA-Z0-9]*(?:\s[^>]*)?/?>""")
        val HTML_BREAK = Regex("""<(?:br|p|div|li|ul|ol|h[1-6]|tr)(?:\s[^>]*)?/?>""", RegexOption.IGNORE_CASE)
        val PARAGRAPH_BREAK = Regex("""\n[ \t]*\n""")

        val CODE = Regex("""`([^`\n]+)`""")
        val ESCAPE = Regex("""\\([\\`*_\{\}\[\]()#+\-.!|~>])""")
        const val ADDRESS = """\(\s*((?:[^()\s]|\([^()\s]*\))+)[^)]*\)"""
        val IMAGE = Regex("""!\[[^\]]*\]$ADDRESS""")
        val LINK = Regex("""\[([^\]]+)\]$ADDRESS""")
        val BARE_ADDRESS = Regex("""https?://[^\s<>"')\]$HOLD_START]+""")

        val HEADING = Regex("""\s{0,3}#{1,6}\s+(.*?)\s*#*\s*""")
        val RULE = Regex("""\s{0,3}(?:(?:\*\s*){3,}|(?:-\s*){3,}|(?:_\s*){3,})""")
        val ITEM = Regex("""\s*[-*+]\s+(\S.*)""")
        val QUOTE = Regex("""\s{0,3}>\s?(.*)""")

        // Stars may stay open over a blank line, as J2K's `emphasisAcrossParagraphs` allows; the others may not.
        const val IN_PARAGRAPH = """(?:[^\n]|\n(?![ \t]*\n))+?"""
        const val LETTER = """[\p{L}\p{N}_]"""
        val EMPHASIS =
            listOf(
                Regex("""\*{3}(?=[^\s*])([\s\S]+?)(?<=[^\s*])\*{3}""") to listOf(STRONG, "em"),
                Regex("""\*{2}(?=\S)([\s\S]+?)(?<=\S)\*{2}""") to listOf(STRONG),
                Regex("""(?<!$LETTER)__(?=\S)($IN_PARAGRAPH)(?<=\S)__(?!$LETTER)""") to listOf(STRONG),
                Regex("""(?<![*\d])\*(?=[^\s*])([^*]+?)(?<=[^\s*])\*(?![*\d])""") to listOf("em"),
                Regex("""(?<!$LETTER)_(?=\S)($IN_PARAGRAPH)(?<=\S)_(?!$LETTER)""") to listOf("em"),
                Regex("""~~(?=\S)($IN_PARAGRAPH)(?<=\S)~~""") to listOf("del"),
            )
    }
}
