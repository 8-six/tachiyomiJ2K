package eu.kanade.tachiyomi.feature.manga.state

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser
import org.jsoup.select.NodeVisitor

/**
 * Turns a source's description into [EntryDescription]. Sources send HTML, Markdown (which J2K renders with Markwon)
 * or plain text, so tags, Markdown links and pictures and HTML entities all become plain text with links kept aside.
 */
object DescriptionParser {
    private val HTML_TAG = Regex("""</?[a-zA-Z][a-zA-Z0-9]*(\s[^>]*)?/?>""")
    private val MARKDOWN_IMAGE = Regex("""!\[[^\]]*]\(\s*([^)\s]+)[^)]*\)""")
    private val MARKDOWN_LINK = Regex("""\[([^\]]+)]\(\s*(https?://[^)\s]+)[^)]*\)""")
    private val BARE_URL = Regex("""https?://[^\s<>"')\]]+""")
    private val TRAILING_SPACES = Regex("""[ \t]+\n""")
    private val EXTRA_BREAKS = Regex("""\n{3,}""")
    private const val TRAILING_PUNCTUATION = ".,;:!?"

    /** [withImages] is J2K's `render_description_images`: without it pictures are left out. */
    fun parse(
        raw: String?,
        withImages: Boolean,
    ): EntryDescription {
        if (raw.isNullOrBlank()) return EntryDescription()

        val parts = if (HTML_TAG.containsMatchIn(raw)) fromHtml(raw) else fromMarkdown(raw)
        val text =
            parts.text
                .replace(TRAILING_SPACES, "\n")
                .replace(EXTRA_BREAKS, "\n\n")
                .trim()

        return EntryDescription(
            text = text,
            links = linksIn(text = text, named = parts.links),
            images = if (withImages) parts.images.distinct() else emptyList(),
        )
    }

    private fun fromHtml(raw: String): Parts {
        val visitor = HtmlText()

        Jsoup.parseBodyFragment(raw).body().traverse(visitor)

        return Parts(text = visitor.text.toString(), links = visitor.links, images = visitor.images)
    }

    private fun fromMarkdown(raw: String): Parts {
        val images = mutableListOf<String>()
        val links = mutableListOf<Pair<String, String>>()
        val withoutImages =
            MARKDOWN_IMAGE.replace(Parser.unescapeEntities(raw, false)) { match ->
                images += match.groupValues[1]
                ""
            }

        val text =
            MARKDOWN_LINK.replace(withoutImages) { match ->
                links += match.groupValues[1] to match.groupValues[2]
                match.groupValues[1]
            }

        return Parts(text = text, links = links, images = images.filter(::isWebAddress))
    }

    // Named links are found in order after the text settles; bare addresses fill the gaps between them.
    private fun linksIn(
        text: String,
        named: List<Pair<String, String>>,
    ): List<DescriptionLink> {
        val found = mutableListOf<DescriptionLink>()
        var from = 0

        for ((label, url) in named) {
            val start = text.indexOf(label, startIndex = from)

            if (start >= 0) {
                found += DescriptionLink(start = start, end = start + label.length, url = url)
                from = start + label.length
            }
        }

        BARE_URL.findAll(text).forEach { match ->
            val url = match.value.trimEnd { char -> char in TRAILING_PUNCTUATION }
            val start = match.range.first
            val end = start + url.length
            val isInside = found.any { link -> start < link.end && end > link.start }

            if (!isInside) found += DescriptionLink(start = start, end = end, url = url)
        }

        return found.sortedBy { link -> link.start }
    }

    private fun isWebAddress(url: String): Boolean = url.startsWith("https://") || url.startsWith("http://")

    private data class Parts(
        val text: String,
        val links: List<Pair<String, String>>,
        val images: List<String>,
    )

    /** Walks the HTML: blocks and `<br>` break lines, `<a>` keeps its address, `<img>` its picture. */
    private class HtmlText : NodeVisitor {
        val text = StringBuilder()
        val links = mutableListOf<Pair<String, String>>()
        val images = mutableListOf<String>()
        private val openLinks = ArrayDeque<Int>()

        override fun head(
            node: Node,
            depth: Int,
        ) {
            when (node) {
                is TextNode -> appendText(node.text())
                is Element -> enter(node)
            }
        }

        override fun tail(
            node: Node,
            depth: Int,
        ) {
            if (node !is Element) return

            val name = node.normalName()

            if (name == "a") leaveLink(node)
            if (name in PARAGRAPHS) breakLine(count = 2)
            if (name in BLOCKS) breakLine(count = 1)
        }

        private fun enter(element: Element) {
            when (element.normalName()) {
                "br" -> {
                    text.append('\n')
                }

                "a" -> {
                    openLinks.addLast(text.length)
                }

                "img" -> {
                    element
                        .absUrl("src")
                        .ifEmpty { element.attr("src") }
                        .takeIf(::isWebAddress)
                        ?.let(images::add)
                }

                "li" -> {
                    breakLine(count = 1)
                    text.append("• ")
                }

                in PARAGRAPHS -> {
                    breakLine(count = 2)
                }

                in BLOCKS -> {
                    breakLine(count = 1)
                }
            }
        }

        private fun leaveLink(element: Element) {
            val start = openLinks.removeLastOrNull() ?: return
            val label = text.substring(start).trim()
            val url = element.attr("href")

            if (label.isNotEmpty() && isWebAddress(url)) links += label to url
        }

        private fun appendText(value: String) {
            val isLineStart = text.isEmpty() || text.last() == '\n'
            val content = if (isLineStart) value.trimStart() else value

            text.append(content)
        }

        private fun breakLine(count: Int) {
            if (text.isEmpty()) return

            val trailing = text.length - text.trimEnd('\n', ' ').length
            val present = text.takeLast(trailing).count { char -> char == '\n' }

            repeat(count - present) { text.append('\n') }
        }

        private companion object {
            val PARAGRAPHS = setOf("p", "h1", "h2", "h3", "h4", "h5", "h6", "blockquote", "ul", "ol")
            val BLOCKS = setOf("div", "li", "tr", "section", "article", "header", "footer")
        }
    }
}
