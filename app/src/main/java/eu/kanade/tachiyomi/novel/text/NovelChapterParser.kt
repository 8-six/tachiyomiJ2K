package eu.kanade.tachiyomi.novel.text

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

// 8SIX -->

/**
 * Turns a chapter's HTML into [NovelChapterContent]: blocks with inline styles over one plain text. Scripts, forms,
 * hidden elements, ads and the site's own "previous / next chapter" links are left out; whitespace is collapsed as a
 * browser does; two line breaks in a row start a new paragraph, as many sites separate paragraphs that way.
 */
object NovelChapterParser {
    fun parse(
        html: String,
        baseUrl: String? = null,
    ): NovelChapterContent {
        if (html.isBlank()) return NovelChapterContent.EMPTY
        if ('<' !in html) return parsePlainText(html)
        val document = if (baseUrl != null) Jsoup.parseBodyFragment(html, baseUrl) else Jsoup.parseBodyFragment(html)
        val builder = Builder()
        builder.walkChildren(document.body(), Context())
        builder.flush()
        return builder.build()
    }

    /** Text without markup: each non-blank line is a paragraph. */
    private fun parsePlainText(text: String): NovelChapterContent {
        val builder = Builder()
        text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            builder.appendText(line, Context())
            builder.flush()
        }
        return builder.build()
    }

    /**
     * What applies to the text being read: the enclosing block's kind and alignment, whether whitespace counts, and the
     * styles the enclosing blocks set on all their text (from their `style` attribute, as an EPUB's CSS ends up).
     */
    private data class Context(
        val kind: NovelTextKind = NovelTextKind.PARAGRAPH,
        val level: Int = 0,
        val align: NovelAlign = NovelAlign.START,
        val preformatted: Boolean = false,
        val styles: List<Pair<NovelStyle, String?>> = emptyList(),
    )

    /** [nested] builders read a table cell: a table inside it is read row by row. */
    private class Builder(
        private val nested: Boolean = false,
    ) {
        private val text = StringBuilder()
        private val blocks = mutableListOf<NovelBlock>()

        private val paragraph = StringBuilder()

        /** Counts ended paragraphs, so an inline element that spans a paragraph end styles only the new one. */
        private var generation = 0
        private val spans = mutableListOf<NovelSpan>()
        private var context = Context()
        private var vertical = false

        fun build() = NovelChapterContent(text.toString(), blocks.toList(), vertical)

        fun walkChildren(
            element: Element,
            context: Context,
        ) {
            element.childNodes().forEach { walk(it, context) }
        }

        private fun walk(
            node: Node,
            context: Context,
        ) {
            when (node) {
                is TextNode -> appendText(node.wholeText, context)
                is Element -> element(node, context)
            }
        }

        private fun element(
            element: Element,
            parent: Context,
        ) {
            val tag = element.normalName()
            if (tag in SKIPPED || isHidden(element) || isAd(element)) return
            if (VERTICAL.containsMatchIn(element.attr("style"))) vertical = true
            val blockStyles = if (tag in BLOCKS || tag in HEADINGS || tag in OTHER_BLOCKS) cssStylesOf(element) else emptyList()
            val context = parent.copy(align = alignOf(element) ?: parent.align, styles = parent.styles + blockStyles)
            when (tag) {
                "br" -> lineBreak(context)
                "hr" -> {
                    flush()
                    addBlock(NovelRuleBlock(nextStart()))
                }
                "img" -> image(element)
                "ruby" -> ruby(element, context)
                "rt", "rp" -> Unit
                in HEADINGS -> block(element, context.copy(kind = NovelTextKind.HEADING, level = tag[1].digitToInt()))
                "blockquote" -> block(element, context.copy(kind = NovelTextKind.QUOTE))
                "pre" -> block(element, context.copy(kind = NovelTextKind.PREFORMATTED, preformatted = true))
                "li" -> {
                    flush()
                    val list = element.parent()
                    val marker = if (list?.normalName() == "ol") "${element.elementSiblingIndex() + 1}. " else "• "
                    appendText(marker, context)
                    walkChildren(element, context)
                    flush()
                }
                "table" -> table(element, context)
                "tr" -> {
                    // A table inside a table cell, or of one column, is read row by row
                    flush()
                    element.children().filter { it.normalName() == "td" || it.normalName() == "th" }.forEachIndexed { index, cell ->
                        if (index > 0) appendText(" │ ", context)
                        val from = paragraph.length
                        walkChildren(cell, context)
                        if (cell.normalName() == "th") addSpan(from, NovelStyle.BOLD)
                    }
                    flush()
                }
                in BLOCKS -> block(element, context)
                else -> inline(element, context)
            }
        }

        private fun block(
            element: Element,
            context: Context,
        ) {
            flush()
            walkChildren(element, context)
            flush()
        }

        private fun inline(
            element: Element,
            context: Context,
        ) {
            val startGeneration = generation
            val start = paragraph.length
            walkChildren(element, context)
            val from = if (generation == startGeneration) start else 0
            stylesOf(element).forEach { (style, value) -> addSpan(from, style, value) }
        }

        private fun table(
            element: Element,
            context: Context,
        ) {
            val rows =
                element.children().flatMap { child ->
                    when (child.normalName()) {
                        "tr" -> listOf(child)
                        "thead", "tbody", "tfoot" -> child.children().filter { it.normalName() == "tr" }
                        else -> emptyList()
                    }
                }
            val cells = rows.map { row -> row.children().filter { it.normalName() == "td" || it.normalName() == "th" } }
            if (nested || cells.maxOfOrNull { it.size }.let { it == null || it < 2 }) {
                block(element, context)
                return
            }
            flush()
            element.children().find { it.normalName() == "caption" }?.let { block(it, context.copy(align = NovelAlign.CENTER)) }
            val text = StringBuilder()
            val parsed = mutableListOf<List<NovelTableCell>>()
            cells.forEach { row ->
                val parsedRow =
                    row.map { cell ->
                        val content =
                            Builder(nested = true)
                                .apply {
                                    walkChildren(cell, Context(align = alignOf(cell) ?: context.align, styles = context.styles))
                                    flush()
                                }.build()
                        val cellText = StringBuilder()
                        val cellSpans = mutableListOf<NovelSpan>()
                        content.blocks.filterIsInstance<NovelTextBlock>().forEach { block ->
                            if (cellText.isNotEmpty()) cellText.append('\n')
                            val shift = cellText.length
                            cellText.append(block.text.replace('\t', ' '))
                            block.spans.forEach { cellSpans += it.copy(start = it.start + shift, end = it.end + shift) }
                        }
                        val header = cell.normalName() == "th"
                        if (header && cellText.isNotEmpty()) cellSpans += NovelSpan(0, cellText.length, NovelStyle.BOLD)
                        val align =
                            alignOf(cell)
                                ?: content.blocks
                                    .filterIsInstance<NovelTextBlock>()
                                    .firstOrNull()
                                    ?.align
                                    ?.takeIf { it != NovelAlign.START }
                                ?: if (header) NovelAlign.CENTER else NovelAlign.START
                        cellText.toString() to NovelTableCell(NovelTextBlock(0, cellText.toString(), cellSpans, align = align), header)
                    }
                // Rows without text are left out
                if (parsedRow.all { it.first.isEmpty() }) return@forEach
                if (text.isNotEmpty()) text.append('\n')
                parsed +=
                    parsedRow.mapIndexed { index, (cellText, cell) ->
                        if (index > 0) text.append('\t')
                        val start = text.length
                        text.append(cellText)
                        cell.copy(block = cell.block.copy(start = start))
                    }
            }
            if (parsed.isEmpty()) return
            addBlock(NovelTableBlock(nextStart(), text.toString(), parsed))
        }

        private fun ruby(
            element: Element,
            context: Context,
        ) {
            val from = paragraph.length
            element.childNodes().forEach { child ->
                if (child is Element && (child.normalName() == "rt" || child.normalName() == "rp")) return@forEach
                walk(child, context)
            }
            val annotation = element.select("rt").joinToString("") { it.text() }.trim()
            if (annotation.isNotEmpty()) addSpan(from, NovelStyle.RUBY, annotation)
        }

        private fun image(element: Element) {
            val source =
                IMAGE_ATTRIBUTES.firstNotNullOfOrNull { attribute ->
                    element.attr(attribute).trim().takeIf { it.isNotEmpty() && !it.startsWith("data:image/gif") }?.let {
                        if (element.baseUri().isNotEmpty()) element.absUrl(attribute).ifEmpty { it } else it
                    }
                } ?: return
            // Tracking pixels
            if (element.attr("width") == "1" || element.attr("height") == "1") return
            flush()
            addBlock(NovelImageBlock(nextStart(), source, element.attr("alt").trim().ifEmpty { null }))
        }

        private fun lineBreak(context: Context) {
            trimTrailingSpaces()
            if (paragraph.isEmpty()) return
            // A second break in a row ends the paragraph
            if (paragraph.endsWith('\n')) {
                flush()
                return
            }
            this.context = context
            paragraph.append('\n')
        }

        fun appendText(
            raw: String,
            context: Context,
        ) {
            val from = paragraph.length
            if (context.preformatted) {
                if (paragraph.isEmpty()) this.context = context
                paragraph.append(raw.replace(' ', ' '))
            } else {
                for (char in raw) {
                    if (char.isWhitespace() || char == ' ') {
                        if (paragraph.isNotEmpty() && !paragraph.last().isWhitespace()) paragraph.append(' ')
                    } else {
                        if (paragraph.isEmpty() || paragraph.all(Char::isWhitespace)) this.context = context
                        paragraph.append(char)
                    }
                }
            }
            context.styles.forEach { (style, value) -> addSpan(from, style, value) }
        }

        private fun addSpan(
            from: Int,
            style: NovelStyle,
            value: String? = null,
        ) {
            if (paragraph.length > from) spans += NovelSpan(from, paragraph.length, style, value)
        }

        private fun trimTrailingSpaces() {
            if (context.preformatted) return
            while (paragraph.isNotEmpty() && paragraph.last() == ' ') paragraph.setLength(paragraph.length - 1)
        }

        /** Ends the paragraph being built, if it has any visible text. */
        fun flush() {
            val preformatted = context.preformatted
            var end = paragraph.length
            while (end > 0 && paragraph[end - 1].isWhitespace()) end--
            var start = 0
            if (!preformatted) {
                while (start < end && paragraph[start].isWhitespace()) start++
            } else {
                while (start < end && paragraph[start] == '\n') start++
            }
            val body = paragraph.substring(start, end)
            val bodySpans =
                spans.mapNotNull { span ->
                    val s = (span.start - start).coerceIn(0, body.length)
                    val e = (span.end - start).coerceIn(0, body.length)
                    if (e > s) span.copy(start = s, end = e) else null
                }
            paragraph.setLength(0)
            spans.clear()
            generation++
            val context = context
            this.context = Context()
            if (body.isEmpty() || isNavigation(body, bodySpans)) return
            val align = if (context.align == NovelAlign.START && isSceneBreak(body)) NovelAlign.CENTER else context.align
            addBlock(NovelTextBlock(nextStart(), body, bodySpans, context.kind, context.level, align))
        }

        private fun nextStart() = if (blocks.isEmpty()) 0 else text.length + 1

        private fun addBlock(block: NovelBlock) {
            if (blocks.isNotEmpty()) text.append('\n')
            when (block) {
                is NovelTextBlock -> text.append(block.text)
                is NovelTableBlock -> text.append(block.text)
                is NovelImageBlock, is NovelRuleBlock -> text.append(NovelImageBlock.OBJECT)
            }
            blocks += block
        }
    }

    private val HEADINGS = setOf("h1", "h2", "h3", "h4", "h5", "h6")
    private val BLOCKS =
        setOf(
            "p",
            "div",
            "section",
            "article",
            "main",
            "aside",
            "header",
            "footer",
            "ul",
            "ol",
            "dl",
            "dt",
            "dd",
            "thead",
            "tbody",
            "tfoot",
            "figure",
            "figcaption",
            "center",
            "address",
            "details",
            "summary",
            "body",
        )
    private val SKIPPED =
        setOf(
            "script",
            "style",
            "iframe",
            "noscript",
            "form",
            "button",
            "input",
            "select",
            "textarea",
            "svg",
            "nav",
            "template",
            "object",
            "embed",
            "audio",
            "video",
            "canvas",
            "link",
            "meta",
            "head",
            "title",
        )

    /** Block elements besides [BLOCKS]; blocks pass their CSS styles on to all the text inside them. */
    private val OTHER_BLOCKS = setOf("blockquote", "pre", "li", "table", "caption", "tr", "td", "th")
    private val VERTICAL = Regex("""writing-mode\s*:\s*(vertical-rl|tb-rl|tb)\b""", RegexOption.IGNORE_CASE)
    private val FONT_SIZE = Regex("""font-size:([0-9.]+)em""")
    private val IMAGE_ATTRIBUTES = listOf("data-src", "data-lazy-src", "data-original", "src")
    private val AD = Regex("""(^|[\s_-])(ads?|adsbygoogle|advert\w*|sponsor\w*)([\s_-]|$)""", RegexOption.IGNORE_CASE)
    private val NAVIGATION =
        Regex(
            """^[\s«»<>←→|\-]*(previous|prev|next|anterior|pr[óo]ximo|siguiente|index|[íi]ndice|table of contents|toc|""" +
                """chapter list|lista de cap[íi]tulos|cap[íi]tulo anterior|pr[óo]ximo cap[íi]tulo|""" +
                """(previous|prev|next) chapter)[\s«»<>←→|\-]*$""",
            RegexOption.IGNORE_CASE,
        )
    private val SCENE_BREAK = Regex("""^[\s*\-_~=#◇◆●•·.o0xX✦❖※]{3,}$""")

    private fun isHidden(element: Element): Boolean {
        val style = element.attr("style").replace(" ", "").lowercase()
        return "display:none" in style || "visibility:hidden" in style || element.hasAttr("hidden")
    }

    private fun isAd(element: Element) = AD.containsMatchIn(element.className()) || AD.containsMatchIn(element.id())

    private fun alignOf(element: Element): NovelAlign? {
        val value =
            element.attr("align").ifEmpty {
                element
                    .attr("style")
                    .lowercase()
                    .substringAfter("text-align:", "")
                    .substringBefore(';')
                    .trim()
            }
        return when (value.lowercase()) {
            "center" -> NovelAlign.CENTER
            "right", "end" -> NovelAlign.END
            "justify" -> NovelAlign.JUSTIFY
            "left", "start" -> NovelAlign.START
            else -> if (element.normalName() == "center") NovelAlign.CENTER else null
        }
    }

    private fun stylesOf(element: Element): List<Pair<NovelStyle, String?>> {
        val styles = mutableListOf<Pair<NovelStyle, String?>>()
        when (element.normalName()) {
            "b", "strong" -> styles += NovelStyle.BOLD to null
            "i", "em", "cite", "dfn", "var" -> styles += NovelStyle.ITALIC to null
            "u", "ins" -> styles += NovelStyle.UNDERLINE to null
            "s", "strike", "del" -> styles += NovelStyle.STRIKE to null
            "sub" -> styles += NovelStyle.SUBSCRIPT to null
            "sup" -> styles += NovelStyle.SUPERSCRIPT to null
            "code", "kbd", "samp", "tt" -> styles += NovelStyle.MONOSPACE to null
            "small" -> styles += NovelStyle.SMALL to null
            "big" -> styles += NovelStyle.BIG to null
            "a" -> {
                val href = element.attr("href").trim()
                if (href.isNotEmpty() && !href.startsWith("javascript:", ignoreCase = true)) {
                    styles += NovelStyle.LINK to (if (element.baseUri().isNotEmpty()) element.absUrl("href").ifEmpty { href } else href)
                }
            }
        }
        return styles + cssStylesOf(element)
    }

    /** Styles from the element's `style` attribute, and its embedded font (`data-novel-font`, set for EPUB fonts). */
    private fun cssStylesOf(element: Element): List<Pair<NovelStyle, String?>> {
        val styles = mutableListOf<Pair<NovelStyle, String?>>()
        val css = element.attr("style").lowercase().replace(" ", "")
        if (css.isNotEmpty()) {
            if (Regex("""font-weight:(bold|bolder|[6-9]00)""").containsMatchIn(css)) styles += NovelStyle.BOLD to null
            if ("font-style:italic" in css || "font-style:oblique" in css) styles += NovelStyle.ITALIC to null
            if ("underline" in css) styles += NovelStyle.UNDERLINE to null
            if ("line-through" in css) styles += NovelStyle.STRIKE to null
            if ("vertical-align:super" in css) styles += NovelStyle.SUPERSCRIPT to null
            if ("vertical-align:sub" in css) styles += NovelStyle.SUBSCRIPT to null
            if ("font-family:monospace" in css) styles += NovelStyle.MONOSPACE to null
            FONT_SIZE.find(css)?.groupValues?.get(1)?.toFloatOrNull()?.let { ratio ->
                if (ratio in 0.5f..2.5f && ratio != 1f) styles += NovelStyle.SIZE to ratio.toString()
            }
        }
        element
            .attr("data-novel-font")
            .trim()
            .takeIf { it.isNotEmpty() }
            ?.let { styles += NovelStyle.FONT to it }
        return styles
    }

    /** A paragraph made only of the site's links such as "Previous chapter | Next chapter". */
    private fun isNavigation(
        text: String,
        spans: List<NovelSpan>,
    ): Boolean {
        if (text.length > 80) return false
        val links = spans.filter { it.style == NovelStyle.LINK }
        if (links.isEmpty()) return false
        val linked = BooleanArray(text.length)
        links.forEach { for (i in it.start until it.end) linked[i] = true }
        val onlyLinks = text.indices.all { linked[it] || !text[it].isLetterOrDigit() }
        if (!onlyLinks) return false
        return links.all { NAVIGATION.matches(text.substring(it.start, it.end)) }
    }

    private fun isSceneBreak(text: String) = text.length <= 40 && SCENE_BREAK.matches(text)
}
// 8SIX <--
