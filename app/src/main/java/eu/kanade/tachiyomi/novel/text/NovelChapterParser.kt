package eu.kanade.tachiyomi.novel.text

import eu.kanade.tachiyomi.novel.document.BoxStyle
import eu.kanade.tachiyomi.novel.document.ChapterKey
import eu.kanade.tachiyomi.novel.document.ComputedStyle
import eu.kanade.tachiyomi.novel.document.DocumentFlow
import eu.kanade.tachiyomi.novel.document.InlinePayload
import eu.kanade.tachiyomi.novel.document.LinkTarget
import eu.kanade.tachiyomi.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.novel.document.NovelOffsetMap
import eu.kanade.tachiyomi.novel.document.ResourceDescriptor
import eu.kanade.tachiyomi.novel.document.ResourceKey
import eu.kanade.tachiyomi.novel.document.ResourceType
import eu.kanade.tachiyomi.novel.document.StyleOrigin
import eu.kanade.tachiyomi.novel.document.TextDirection
import eu.kanade.tachiyomi.novel.document.WritingMode
import eu.kanade.tachiyomi.novel.epub.NovelCss
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.security.MessageDigest

// 8SIX -->

/** Normalizes chapter HTML into native blocks and canonical UTF-16 text. */
internal object NovelChapterParser {
    private const val NORMALIZATION_VERSION = 2

    fun parse(
        html: String,
        baseUrl: String? = null,
        key: ChapterKey = ChapterKey(0, "", ""),
        localResources: Set<String> = emptySet(),
        inputRevision: String? = null,
        pluginCss: NovelCss? = null,
        registerResource: (ResourceKey, String) -> Unit = { _, _ -> },
    ): NovelChapterDocument {
        val full = Jsoup.parse(html, baseUrl.orEmpty())
        // A chapter response cannot replace its provider's base with untrusted markup.
        full.setBaseUri(baseUrl.orEmpty())
        if (pluginCss != null && '<' in html) {
            val css =
                NovelCss.parse(
                    full
                        .select("style")
                        .asSequence()
                        .take(16)
                        .joinToString("\n") { it.data().take(16_384) },
                    384,
                )
            css.plus(pluginCss).apply(full, emptyMap(), maxElements = 16_000, readerColors = true)
        }
        val resources = Resources(key, localResources, registerResource, readerColors = pluginCss != null)
        val builder = normalize(html, full, resources)
        val text = builder.text.toString()
        val revision =
            listOf(
                NORMALIZATION_VERSION.toString(),
                baseUrl.orEmpty(),
                inputRevision.orEmpty(),
                localResources.sorted().joinToString("\u0000"),
                if (pluginCss == null) html else full.outerHtml(),
            ).joinToString("\u0000")
        val legacy =
            if (builder.changedOffsets) {
                normalize(html, Jsoup.parseBodyFragment(html, baseUrl.orEmpty()), Resources(key), legacy = true).text.toString()
            } else {
                text
            }
        return NovelChapterDocument(
            key,
            digest(revision),
            text,
            builder.blocks.toList(),
            builder.anchors.toMap(),
            resources.descriptors.toMap(),
            builder.documentFlow,
            NovelOffsetMap(legacy, text),
            full
                .select("[id]")
                .asSequence()
                .filter { it.attr("role") == "doc-footnote" || it.attr("epub:type") in setOf("footnote", "endnote") }
                .filter { it.id() in builder.anchors }
                .take(256)
                .associate { it.id() to it.text().take(4_096) },
        )
    }

    internal fun digest(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun normalize(
        html: String,
        document: Document,
        resources: Resources,
        legacy: Boolean = false,
    ): Builder {
        val builder = Builder(resources, legacy)
        if ('<' !in html) {
            html.lineSequence().forEach { line ->
                builder.appendText(if (legacy) line.trim() else line.trim(::isHtmlSpace), Context())
                builder.flush()
            }
        } else {
            val body = document.body()
            if (legacy) {
                builder.walkChildren(body, Context())
            } else {
                val root = contextOf(body.parent()!!, Context(), resources)
                builder.walkRoot(body, root)
            }
            builder.flush()
        }
        return builder
    }

    private class Resources(
        val chapter: ChapterKey,
        val local: Set<String> = emptySet(),
        val register: (ResourceKey, String) -> Unit = { _, _ -> },
        val readerColors: Boolean = false,
    ) {
        val descriptors = mutableMapOf<ResourceKey, ResourceDescriptor>()

        fun add(
            uri: String,
            type: ResourceType,
            size: BoxStyle = BoxStyle(),
        ): ResourceKey {
            val key = ResourceKey(chapter, digest("${type.name}:$uri"))
            descriptors[key] = ResourceDescriptor(type, size)
            register(key, uri)
            return key
        }
    }

    private data class Property(
        val style: NovelStyle,
        val value: String? = null,
        val payload: InlinePayload? = null,
        val origin: StyleOrigin = StyleOrigin.NATIVE,
        val flow: DocumentFlow? = null,
    )

    private data class Context(
        val kind: NovelTextKind = NovelTextKind.PARAGRAPH,
        val level: Int = 0,
        val align: NovelAlign = NovelAlign.START,
        val preformatted: Boolean = false,
        val styles: List<Property> = emptyList(),
        val flow: DocumentFlow = DocumentFlow(),
        val semantic: List<BlockSemantic> = emptyList(),
        val background: Int? = null,
        val foreground: Int? = null,
    ) {
        fun computed(box: BoxStyle = BoxStyle()) = ComputedStyle(flow, box.copy(background = background, foreground = foreground))
    }

    /** [nested] builders read a table cell: a table inside it is read row by row. */
    private class Builder(
        private val resources: Resources,
        private val legacy: Boolean = false,
        private val nested: Boolean = false,
    ) {
        val text = StringBuilder()
        val blocks = mutableListOf<NovelBlock>()
        val anchors = linkedMapOf<String, Int>()
        var changedOffsets = false
            private set
        var documentFlow = DocumentFlow()
            private set

        private val paragraph = StringBuilder()
        private val pendingAnchors = linkedMapOf<String, Int>()
        private val spans = mutableListOf<NovelSpan>()
        private var context = Context()

        fun walkRoot(
            body: Element,
            parent: Context,
        ) {
            val root = contextOf(body, parent, resources)
            documentFlow = root.flow
            if (root != Context()) changedOffsets = true
            if (isHidden(body) || body.parent()?.let { isHidden(it) } == true) {
                changedOffsets = true
                return
            }
            body.parent()?.let(::anchor)
            anchor(body)
            walkChildren(body, root)
        }

        private fun anchor(element: Element) {
            val id = element.id().ifEmpty { element.attr("name").takeIf { element.normalName() == "a" }.orEmpty() }
            if (!legacy && id.isNotEmpty()) pendingAnchors.putIfAbsent(id, paragraph.length)
        }

        private fun commitAnchors(
            start: Int,
            leading: Int,
            length: Int,
        ) {
            pendingAnchors.forEach { (id, offset) -> anchors.putIfAbsent(id, start + (offset - leading).coerceIn(0, length)) }
            pendingAnchors.clear()
        }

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
            if (tag in SKIPPED) return
            if (isHidden(element, legacy) || isAd(element, legacy)) {
                if (!legacy && (!isHidden(element, true) && !isAd(element, true))) changedOffsets = true
                return
            }
            if (!legacy && (isHidden(element, true) || isAd(element, true) || element.hasAttr("style") && tag == "a")) changedOffsets = true
            // The old renderer used a chapter-wide flag even for an inline writing mode.
            if (!legacy && tag == "a" && linkOf(element, false) != linkOf(element, true)) changedOffsets = true
            val inherited =
                if (legacy) {
                    parent.copy(
                        styles = parent.styles + linkOf(element, legacy),
                    )
                } else {
                    contextOf(element, parent, resources)
                }
            if (!legacy && documentFlow.writingMode == WritingMode.HORIZONTAL && inherited.flow.writingMode != WritingMode.HORIZONTAL) {
                documentFlow = documentFlow.copy(writingMode = inherited.flow.writingMode)
            }
            if (tag in HEADINGS || tag in BLOCKS || tag in BREAKING_BLOCKS || tag == "hr") flush()
            if (tag != "img") anchor(element)
            if (!legacy && inherited.preformatted != parent.preformatted) changedOffsets = true
            val context =
                when (tag) {
                    in HEADINGS -> inherited.copy(kind = NovelTextKind.HEADING, level = tag[1].digitToInt())
                    "blockquote" -> inherited.copy(kind = NovelTextKind.QUOTE)
                    "pre" -> inherited.copy(kind = NovelTextKind.PREFORMATTED, preformatted = true)
                    else -> inherited
                }
            when (tag) {
                "br" -> lineBreak(context)
                "hr" -> addBlock(NovelRuleBlock(nextStart(), context.computed(), context.semantic))
                "img" -> image(element, context)
                "ruby" -> ruby(element, context)
                "rt", "rp" -> Unit
                "li" -> {
                    val list = element.parent()
                    val oldMarker = if (list?.normalName() == "ol") "${element.elementSiblingIndex() + 1}. " else "• "
                    val marker = if (legacy) BlockSemantic("li", oldMarker) else listMarker(element)
                    if (marker.marker != oldMarker) changedOffsets = true
                    val item = context.copy(semantic = context.semantic.dropLast(1) + marker)
                    appendText(marker.marker.orEmpty(), item)
                    walkChildren(element, item)
                    flush()
                }
                "table" -> table(element, context)
                "tr" -> {
                    // A table inside a table cell, or of one column, is read row by row.
                    element.children().filter { it.normalName() == "td" || it.normalName() == "th" }.forEachIndexed { index, cell ->
                        if (!legacy && isHidden(cell)) {
                            changedOffsets = true
                            return@forEachIndexed
                        }
                        if (index > 0) appendText(" │ ", context)
                        anchor(cell)
                        val cellContext = if (legacy) context else contextOf(cell, context, resources)
                        walkChildren(cell, cellContext)
                    }
                    flush()
                }
                in BLOCKS, in HEADINGS, "blockquote", "pre" -> block(element, context)
                else -> walkChildren(element, context)
            }
        }

        private fun block(
            element: Element,
            context: Context,
        ) {
            walkChildren(element, context)
            flush()
        }

        private fun listMarker(item: Element): BlockSemantic {
            val list = item.parent()
            val level = item.parents().count { it.normalName() in LISTS }
            if (list?.normalName() != "ol") return BlockSemantic("li", "• ", level)
            val items = list.children().filter { it.normalName() == "li" }
            val step = if (list.hasAttr("reversed")) -1 else 1
            var ordinal = list.attr("start").toIntOrNull() ?: if (step < 0) items.size else 1
            for (sibling in items) {
                ordinal = sibling.attr("value").toIntOrNull() ?: ordinal
                if (sibling == item) break
                ordinal += step
            }
            // shortcut: preserve marker type on the list; phase 3 adds alphabetic and Roman numbering.
            val markerType = item.attr("type").ifEmpty { list.attr("type") }.ifEmpty { null }
            return BlockSemantic("li", "$ordinal. ", level, ordinal, markerType)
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
            val visibleRows = if (legacy) rows else rows.filterNot { isHidden(it) || it.parent()?.let { group -> isHidden(group) } == true }
            val cells =
                visibleRows.map { row ->
                    row.children().filter { cell -> cell.normalName() in TABLE_CELLS && (legacy || !isHidden(cell)) }
                }
            if (visibleRows.size != rows.size ||
                cells.zip(visibleRows).any { (row, element) ->
                    row.size != element.children().count { it.normalName() in TABLE_CELLS }
                }
            ) {
                changedOffsets = true
            }
            if (nested || cells.maxOfOrNull { it.size }.let { it == null || it < 2 }) {
                block(element, context)
                return
            }
            element.children().find { it.normalName() == "caption" }?.let {
                if (!legacy && isHidden(it)) {
                    changedOffsets = true
                } else {
                    anchor(it)
                    block(it, context.copy(align = NovelAlign.CENTER))
                }
            }
            val text = StringBuilder()
            val parsed = mutableListOf<List<NovelTableCell>>()
            val tableAnchors = linkedMapOf<String, Int>()
            val occupiedUntil = mutableMapOf<Int, Int>()
            cells.forEachIndexed { rowIndex, row ->
                val parsedRow =
                    row.map { cell ->
                        val rowElement = visibleRows[rowIndex]
                        val cellContext =
                            if (legacy) {
                                Context()
                            } else {
                                val group = rowElement.parent()!!.takeUnless { it == element }
                                val groupContext = group?.let { contextOf(it, context, resources) } ?: context
                                contextOf(cell, contextOf(rowElement, groupContext, resources), resources)
                            }
                        val content =
                            Builder(resources, legacy, nested = true).apply {
                                anchor(cell)
                                walkChildren(cell, cellContext)
                                flush()
                            }
                        if (content.changedOffsets) changedOffsets = true
                        val cellText = StringBuilder()
                        val cellSpans = mutableListOf<NovelSpan>()
                        val cellAnchors = linkedMapOf<String, Int>()
                        content.blocks.filterIsInstance<NovelTextBlock>().forEach { block ->
                            if (cellText.isNotEmpty()) cellText.append('\n')
                            val shift = cellText.length
                            cellText.append(block.text.replace('\t', ' '))
                            block.spans.forEach { cellSpans += it.copy(start = it.start + shift, end = it.end + shift) }
                            content.anchors.forEach { (id, offset) ->
                                if (offset in block.start..block.end) cellAnchors[id] = shift + offset - block.start
                            }
                        }
                        val header = cell.normalName() == "th"
                        if (header && cellText.isNotEmpty() && cellSpans.none { it.style == NovelStyle.BOLD }) {
                            cellSpans += NovelSpan(0, cellText.length, NovelStyle.BOLD)
                        }
                        val align =
                            alignOf(cell)
                                ?: content.blocks
                                    .filterIsInstance<NovelTextBlock>()
                                    .firstOrNull()
                                    ?.align
                                    ?.takeIf { it != NovelAlign.START }
                                ?: if (header) NovelAlign.CENTER else NovelAlign.START
                        val block =
                            NovelTextBlock(
                                0,
                                cellText.toString(),
                                cellSpans,
                                align = align,
                                style = cellContext.computed(),
                                semantic = cellContext.semantic,
                            )
                        Triple(block, cell, cellAnchors)
                    }
                // Preserve the legacy tab and newline separators and omit rows without text.
                if (parsedRow.all { it.first.text.isEmpty() }) return@forEachIndexed
                if (text.isNotEmpty()) text.append('\n')
                var column = 0
                parsed +=
                    parsedRow.mapIndexed { index, (block, element, cellAnchors) ->
                        if (index > 0) text.append('\t')
                        val start = text.length
                        text.append(block.text)
                        cellAnchors.forEach { (id, offset) -> tableAnchors.putIfAbsent(id, start + offset) }
                        val rowSpan = element.attr("rowspan").toIntOrNull()?.coerceIn(1, 1000) ?: 1
                        val columnSpan = element.attr("colspan").toIntOrNull()?.coerceIn(1, 1000) ?: 1
                        while ((column until column + columnSpan).any { (occupiedUntil[it] ?: 0) > rowIndex }) column++
                        val position = column
                        repeat(columnSpan) { occupiedUntil[column++] = rowIndex + rowSpan }
                        NovelTableCell(block.copy(start = start), element.normalName() == "th", rowIndex, position, rowSpan, columnSpan)
                    }
            }
            if (parsed.isEmpty()) return
            val start = nextStart()
            addBlock(NovelTableBlock(start, text.toString(), parsed, context.computed(), context.semantic))
            tableAnchors.forEach { (id, offset) -> anchors.putIfAbsent(id, start + offset) }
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
            if (annotation.isNotEmpty()) addSpan(from, Property(NovelStyle.RUBY, annotation, InlinePayload.Ruby(annotation)))
        }

        private fun image(
            element: Element,
            context: Context,
        ) {
            // Tracking pixels are neither content nor a resource to load.
            if (element.attr("width") == "1" || element.attr("height") == "1") return
            val source =
                IMAGE_ATTRIBUTES.firstNotNullOfOrNull { attribute ->
                    val raw = element.attr(attribute).trim()
                    if (raw.isEmpty() || raw.startsWith("data:image/gif")) return@firstNotNullOfOrNull null
                    val url = if (raw in resources.local) raw else element.absUrl(attribute).ifEmpty { raw }
                    if (legacy || url in resources.local || url.toHttpUrlOrNull() != null || EMBEDDED_IMAGE.matches(url)) url else null
                }
            if (source == null) {
                if (IMAGE_ATTRIBUTES.any { element.attr(it).isNotBlank() }) changedOffsets = true
                return
            }
            flush()
            anchor(element)
            val size = BoxStyle(dimension(element, "width"), dimension(element, "height"))
            val key = resources.add(source, ResourceType.IMAGE, size)
            addBlock(
                NovelImageBlock(nextStart(), key, element.attr("alt").trim().ifEmpty { null }, context.computed(size), context.semantic),
            )
        }

        private fun dimension(
            element: Element,
            name: String,
        ) = element.attr(name).toIntOrNull()?.takeIf { it > 0 }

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
                paragraph.append(if (legacy) raw.replace(' ', ' ') else raw)
                if (!legacy) changedOffsets = true
            } else {
                for (char in raw) {
                    if (if (legacy) char.isWhitespace() else isHtmlSpace(char)) {
                        val last = paragraph.lastOrNull()
                        if (last != null && !isHtmlSpace(last)) paragraph.append(' ')
                    } else {
                        if (paragraph.isEmpty()) this.context = context
                        if (!legacy && char.isWhitespace()) changedOffsets = true
                        paragraph.append(char)
                    }
                }
            }
            context.styles.forEach { addSpan(from, it) }
            if (context.flow != this.context.flow) addSpan(from, Property(NovelStyle.FLOW, flow = context.flow))
        }

        private fun addSpan(
            from: Int,
            property: Property,
        ) {
            val end = paragraph.length
            if (end <= from) return
            val span = NovelSpan(from, end, property.style, property.value, property.payload, property.origin, property.flow)
            val adjacent = spans.indexOfLast { it.style == span.style }
            if (adjacent >= 0 && spans[adjacent].end == from && spans[adjacent].copy(start = from, end = end) == span) {
                spans[adjacent] = spans[adjacent].copy(end = end)
            } else {
                spans += span
            }
        }

        private fun trimTrailingSpaces() {
            if (context.preformatted) return
            while (paragraph.isNotEmpty() && paragraph.last() == ' ') paragraph.setLength(paragraph.length - 1)
        }

        /** Ends the paragraph being built, if it has any visible text. */
        fun flush() {
            val preformatted = context.preformatted
            var end = paragraph.length
            var start = 0
            if (legacy) {
                while (end > 0 && paragraph[end - 1].isWhitespace()) end--
                while (start < end && if (preformatted) paragraph[start] == '\n' else paragraph[start].isWhitespace()) start++
            } else if (!preformatted) {
                while (end > 0 && isHtmlSpace(paragraph[end - 1])) end--
                while (start < end && isHtmlSpace(paragraph[start])) start++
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
            val context = context
            this.context = Context()
            if (body.isEmpty() || body.all(Char::isWhitespace) || isNavigation(body, bodySpans)) return
            val align = if (context.align == NovelAlign.START && isSceneBreak(body)) NovelAlign.CENTER else context.align
            commitAnchors(nextStart(), start, body.length)
            addBlock(NovelTextBlock(nextStart(), body, bodySpans, context.kind, context.level, align, context.computed(), context.semantic))
        }

        private fun nextStart() = if (blocks.isEmpty()) 0 else text.length + 1

        private fun addBlock(block: NovelBlock) {
            commitAnchors(block.start, 0, block.length)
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
    private val BREAKING_BLOCKS = setOf("blockquote", "pre", "li", "table", "tr")
    private val SEMANTIC_BLOCKS = BLOCKS + HEADINGS + OTHER_BLOCKS + setOf("hr", "img", "caption", "bdi", "bdo")
    private val LISTS = setOf("ol", "ul")
    private val TABLE_CELLS = setOf("td", "th")
    private val TESTED_AD_MARKERS = setOf("ads-box", "adsbygoogle")
    private val EMBEDDED_IMAGE = Regex("""data:image/(?:png|jpeg|webp);base64,[a-zA-Z0-9+/]+=*""", RegexOption.IGNORE_CASE)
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

    private fun isHtmlSpace(char: Char) = char == ' ' || char == '\t' || char == '\n' || char == '\r' || char == '\u000c'

    private fun declarations(element: Element): Map<String, String> {
        val values = mutableMapOf<String, String>()
        val important = mutableSetOf<String>()
        element.attr("style").split(';').forEach { declaration ->
            val property = declaration.substringBefore(':').trim().lowercase()
            val raw = declaration.substringAfter(':', "").trim().lowercase()
            val priority = raw.endsWith("!important")
            if (priority) important += property
            if (priority || property !in important) values[property] = raw.substringBefore('!').trim()
        }
        return values
    }

    private fun isHidden(
        element: Element,
        legacy: Boolean = false,
    ): Boolean {
        if (element.hasAttr("hidden")) return true
        if (legacy) {
            val style = element.attr("style").replace(" ", "").lowercase()
            return "display:none" in style || "visibility:hidden" in style
        }
        val css = declarations(element)
        return css["display"] == "none" || css["visibility"] == "hidden"
    }

    private fun isAd(
        element: Element,
        legacy: Boolean,
    ) = if (legacy) {
        AD.containsMatchIn(element.className()) || AD.containsMatchIn(element.id())
    } else {
        element.id() in TESTED_AD_MARKERS || element.classNames().any { it in TESTED_AD_MARKERS }
    }

    private fun alignOf(
        element: Element,
        declarations: Map<String, String> = declarations(element),
    ): NovelAlign? =
        when ((declarations["text-align"] ?: element.attr("align")).lowercase()) {
            "center" -> NovelAlign.CENTER
            "right", "end" -> NovelAlign.END
            "justify" -> NovelAlign.JUSTIFY
            "left", "start" -> NovelAlign.START
            else -> if (element.normalName() == "center") NovelAlign.CENTER else null
        }

    private fun linkOf(
        element: Element,
        legacy: Boolean,
    ): List<Property> {
        if (element.normalName() != "a") return emptyList()
        val href = element.attr("href").trim()
        val url = element.absUrl("href").ifEmpty { href }
        val target =
            when {
                href.isEmpty() || href.startsWith("javascript:", ignoreCase = true) -> null
                href.startsWith('#') -> LinkTarget.Anchor(href.drop(1))
                legacy || url.toHttpUrlOrNull() != null || (element.baseUri().isEmpty() && href.startsWith('/')) -> LinkTarget.External(url)
                else -> null
            }
        return if (target == null) emptyList() else listOf(Property(NovelStyle.LINK, payload = InlinePayload.Link(target)))
    }

    private fun contextOf(
        element: Element,
        parent: Context,
        resources: Resources,
    ): Context {
        val tag = element.normalName()
        val css = declarations(element)
        val styles = parent.styles.toMutableList()
        val native =
            when (tag) {
                "b", "strong", "th" -> NovelStyle.BOLD
                "i", "em", "cite", "dfn", "var" -> NovelStyle.ITALIC
                "u", "ins" -> NovelStyle.UNDERLINE
                "s", "strike", "del" -> NovelStyle.STRIKE
                "sub" -> NovelStyle.SUBSCRIPT
                "sup" -> NovelStyle.SUPERSCRIPT
                "code", "kbd", "samp", "tt" -> NovelStyle.MONOSPACE
                "small" -> NovelStyle.SMALL
                "big" -> NovelStyle.BIG
                else -> null
            }
        if (native != null && styles.none { it.style == native }) styles += Property(native)
        styles += linkOf(element, legacy = false)

        fun override(
            kind: NovelStyle,
            enabled: Boolean,
        ) {
            styles.removeAll { it.style == kind }
            if (enabled) styles += Property(kind, origin = StyleOrigin.AUTHOR)
        }
        css["font-weight"]?.let { weight ->
            if (weight in setOf("bold", "bolder", "normal", "lighter") || (weight.toIntOrNull() ?: 0) in 1..1000) {
                override(NovelStyle.BOLD, weight == "bold" || weight == "bolder" || (weight.toIntOrNull() ?: 0) >= 600)
            }
        }
        css["font-style"]?.let { value ->
            if (value in setOf("italic", "normal") || value.startsWith("oblique")) override(NovelStyle.ITALIC, value != "normal")
        }
        (css["text-decoration-line"] ?: css["text-decoration"])?.let { value ->
            val tokens = value.split(' ')
            override(NovelStyle.UNDERLINE, "underline" in tokens)
            override(NovelStyle.STRIKE, "line-through" in tokens)
        }
        css["vertical-align"]?.let { value ->
            override(NovelStyle.SUBSCRIPT, value == "sub")
            override(NovelStyle.SUPERSCRIPT, value == "super")
        }
        if (css["font-family"]?.startsWith("monospace") == true) override(NovelStyle.MONOSPACE, true)
        val ratio = css["font-size"]?.takeIf { it.endsWith("em") }?.removeSuffix("em")?.toFloatOrNull()
        if (ratio != null && ratio in 0.5f..2.5f && ratio != 1f) {
            styles += Property(NovelStyle.SIZE, ratio.toString(), origin = StyleOrigin.AUTHOR)
        }
        val font = element.attr("data-novel-font")
        if (font in resources.local) {
            styles.removeAll { it.style == NovelStyle.FONT }
            val key = resources.add(font, ResourceType.FONT)
            styles += Property(NovelStyle.FONT, payload = InlinePayload.Font(key), origin = StyleOrigin.AUTHOR)
        }
        val flow =
            DocumentFlow(
                element
                    .attr("lang")
                    .ifEmpty { element.attr("xml:lang") }
                    .ifEmpty { parent.flow.language.orEmpty() }
                    .ifEmpty { null },
                when (css["direction"] ?: element.attr("dir").lowercase()) {
                    "ltr" -> TextDirection.LTR
                    "rtl" -> TextDirection.RTL
                    "auto" -> TextDirection.AUTO
                    else -> if (tag == "bdi") TextDirection.AUTO else parent.flow.direction
                },
                when (css["writing-mode"]) {
                    "vertical-rl", "tb-rl", "tb" -> WritingMode.VERTICAL_RL
                    "vertical-lr" -> WritingMode.VERTICAL_LR
                    "horizontal-tb" -> WritingMode.HORIZONTAL
                    else -> parent.flow.writingMode
                },
            )
        val semantic = if (tag in SEMANTIC_BLOCKS) parent.semantic + BlockSemantic(tag) else parent.semantic
        val preformatted =
            when (css["white-space"]) {
                "pre", "pre-wrap", "break-spaces" -> true
                "normal", "nowrap" -> false
                else -> parent.preformatted
            }

        fun opaqueColor(property: String): Int? =
            css[property]
                ?.takeIf { it.startsWith("#") && it.length == 7 }
                ?.substring(1)
                ?.toIntOrNull(16)
                ?.or(0xFF000000.toInt())
        return parent.copy(
            align = alignOf(element, css) ?: parent.align,
            styles = styles,
            flow = flow,
            semantic = semantic,
            preformatted = preformatted,
            background = if (resources.readerColors) opaqueColor("background-color") ?: parent.background else null,
            foreground = if (resources.readerColors) opaqueColor("color") ?: parent.foreground else null,
        )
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
