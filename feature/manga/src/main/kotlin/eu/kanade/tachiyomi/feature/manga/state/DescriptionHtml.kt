package eu.kanade.tachiyomi.feature.manga.state

import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.select.NodeVisitor

private const val LINK = "a"
private const val RULE = "———"

/** Walks a description's HTML: blocks and `<br>` break lines, `<a>` keeps its address and `<img>` its picture. */
internal class DescriptionHtml : NodeVisitor {
    val text = StringBuilder()
    val styles = mutableListOf<DescriptionStyle>()
    val links = mutableListOf<DescriptionLink>()
    val images = mutableListOf<String>()
    private val starts = ArrayDeque<Int>()

    override fun head(
        node: Node,
        depth: Int,
    ) {
        when (node) {
            is TextNode -> appendText(node.wholeText)
            is Element -> enter(node)
        }
    }

    override fun tail(
        node: Node,
        depth: Int,
    ) {
        if (node !is Element) return

        val name = node.normalName()

        if (name == LINK || name in MARKS) leave(element = node, start = starts.removeLast())
        if (name in PARAGRAPHS) breakLine(count = 2)
        if (name in BLOCKS) breakLine(count = 1)
    }

    private fun enter(element: Element) {
        val name = element.normalName()

        when (name) {
            "br" -> {
                text.append('\n')
            }

            "hr" -> {
                breakLine(count = 1)
                text.append(RULE)
                breakLine(count = 1)
            }

            "img" -> {
                element.attr("src").takeIf(::isWebAddress)?.let(images::add)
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

        if (name == LINK || name in MARKS) starts.addLast(text.length)
    }

    // The white space at either end of a tag is not part of what it marks.
    private fun leave(
        element: Element,
        start: Int,
    ) {
        val content = text.substring(start)
        val from = start + content.length - content.trimStart().length
        val to = start + content.trimEnd().length

        if (from >= to) return

        val mark = MARKS[element.normalName()]
        val url = element.attr("href")

        if (mark != null) {
            styles += DescriptionStyle(start = from, end = to, mark = mark)
        } else if (isWebAddress(url)) {
            links += DescriptionLink(start = from, end = to, url = url)
        }
    }

    private fun appendText(value: String) {
        val isLineStart = text.isEmpty() || text.last() == '\n'
        val line = value.replace(LINE_FEEDS, " ")

        text.append(if (isLineStart) line.trimStart() else line)
    }

    private fun breakLine(count: Int) {
        if (text.isEmpty()) return

        val trailing = text.length - text.trimEnd('\n', ' ').length
        val present = text.takeLast(trailing).count { char -> char == '\n' }

        repeat(count - present) { text.append('\n') }
    }

    private companion object {
        val LINE_FEEDS = Regex("""\s*\n\s*""")
        val HEADINGS = setOf("h1", "h2", "h3", "h4", "h5", "h6")
        val PARAGRAPHS = setOf("p", "blockquote", "ul", "ol") + HEADINGS
        val BLOCKS = setOf("div", "li", "tr", "section", "article", "header", "footer")
        val MARKS =
            mapOf(
                "b" to DescriptionMark.BOLD,
                "strong" to DescriptionMark.BOLD,
                "i" to DescriptionMark.ITALIC,
                "em" to DescriptionMark.ITALIC,
                "blockquote" to DescriptionMark.ITALIC,
                "s" to DescriptionMark.STRIKE,
                "del" to DescriptionMark.STRIKE,
                "strike" to DescriptionMark.STRIKE,
                "code" to DescriptionMark.CODE,
            ) + HEADINGS.associateWith { DescriptionMark.HEADING }
    }
}

private fun isWebAddress(url: String): Boolean = url.startsWith("https://") || url.startsWith("http://")
