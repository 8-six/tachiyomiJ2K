@file:Suppress(
    "CognitiveComplexMethod",
    "CyclomaticComplexMethod",
    "LongMethod",
    "TooManyFunctions",
) // The HTML walk ported from J2K keeps one builder's state together; splitting it scatters that state.

package eu.kanade.tachiyomi.core.novel.text

import eu.kanade.tachiyomi.core.novel.document.BoxStyle
import eu.kanade.tachiyomi.core.novel.document.ChapterKey
import eu.kanade.tachiyomi.core.novel.document.ComputedStyle
import eu.kanade.tachiyomi.core.novel.document.DocumentFlow
import eu.kanade.tachiyomi.core.novel.document.InlinePayload
import eu.kanade.tachiyomi.core.novel.document.LinkTarget
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.document.NovelOffsetMap
import eu.kanade.tachiyomi.core.novel.document.ResourceDescriptor
import eu.kanade.tachiyomi.core.novel.document.ResourceKey
import eu.kanade.tachiyomi.core.novel.document.ResourceType
import eu.kanade.tachiyomi.core.novel.document.StyleOrigin
import eu.kanade.tachiyomi.core.novel.document.TextDirection
import eu.kanade.tachiyomi.core.novel.document.WritingMode
import eu.kanade.tachiyomi.core.novel.epub.NovelCss
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.security.MessageDigest

/** Normalizes chapter HTML into native blocks and canonical UTF-16 text. */
object NovelChapterParser {
    private const val NORMALIZATION_VERSION = 2
    private const val STYLE = "style"
    private const val CENTER = "center"
    private const val BLOCKQUOTE = "blockquote"
    private const val TABLE = "table"
    private const val CAPTION = "caption"
    private const val NORMAL = "normal"
    private const val MAX_FOOTNOTES = 256
    private const val MAX_FOOTNOTE_LENGTH = 4_096
    private const val BOLD_WEIGHT = 600
    private const val HEX_COLOR_LENGTH = 7
    private const val HEX_RADIX = 16
    private const val MAX_NAVIGATION_LENGTH = 80
    private const val MAX_SCENE_BREAK_LENGTH = 40
    private val FONT_WEIGHTS = 1..1000
    private val FONT_SIZE_RATIOS = 0.5f..2.5f
    private val FONT_WEIGHT_KEYWORDS = setOf("bold", "bolder", NORMAL, "lighter")
    private val FONT_STYLE_KEYWORDS = setOf("italic", NORMAL)
    private val FOOTNOTE_TYPES = setOf("footnote", "endnote")
    private val RUBY_ANNOTATIONS = setOf("rt", "rp")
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
            CENTER,
            "address",
            "details",
            "summary",
            "body",
        )

    private val SKIPPED =
        setOf(
            "script",
            STYLE,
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

    // Besides BLOCKS, these elements also pass their CSS styles on to all the text inside them.
    private val OTHER_BLOCKS = setOf(BLOCKQUOTE, "pre", "li", TABLE, CAPTION, "tr", "td", "th")

    private val BREAKING_BLOCKS = setOf(BLOCKQUOTE, "pre", "li", TABLE, "tr")
    private val FLUSHING_TAGS = HEADINGS + BLOCKS + BREAKING_BLOCKS + "hr"
    private val SEMANTIC_BLOCKS = BLOCKS + HEADINGS + OTHER_BLOCKS + setOf("hr", "img", CAPTION, "bdi", "bdo")
    private val LISTS = setOf("ol", "ul")
    private val TABLE_CELLS = setOf("td", "th")
    private val TESTED_AD_MARKERS = setOf("ads-box", "adsbygoogle")

    private val EMBEDDED_IMAGE =
        Regex("""data:image/(?:png|jpeg|webp);base64,[a-zA-Z0-9+/]+=*""", RegexOption.IGNORE_CASE)

    private val IMAGE_ATTRIBUTES = listOf("data-src", "data-lazy-src", "data-original", "src")
    private val AD = Regex("""(^|[\s_-])(ads?|adsbygoogle|advert\w*|sponsor\w*)([\s_-]|$)""", RegexOption.IGNORE_CASE)

    private val NAVIGATION =
        Regex(
            """^[\s«»<>←→|\-]*(previous|prev|next|anterior|pr[óo]ximo|siguiente|index|""" +
                """[íi]ndice|table of contents|toc|""" +
                """chapter list|lista de cap[íi]tulos|cap[íi]tulo anterior|pr[óo]ximo cap[íi]tulo|""" +
                """(previous|prev|next) chapter)[\s«»<>←→|\-]*$""",
            RegexOption.IGNORE_CASE,
        )

    // A path without a scheme, such as `s2.xhtml#n1` or `../Text/s2.xhtml`; `mailto:` and other schemes stay out.
    private val RELATIVE_LINK = Regex("""^(?![a-zA-Z][a-zA-Z0-9+.-]*:)(?!//)[^\s]+$""")

    private val SCENE_BREAK = Regex("""^[\s*\-_~=#◇◆●•·.o0xX✦❖※]{3,}$""")

    @Suppress("LongParameterList") // Every input but the HTML is optional, and callers pass the ones they have by name.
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

        if (pluginCss != null && '<' in html) applyStyles(full, pluginCss)

        val resources =
            Resources(
                chapter = key,
                local = localResources,
                register = registerResource,
                hasReaderColors = pluginCss != null,
            )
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
            if (builder.hasChangedOffsets) {
                normalize(
                    html = html,
                    document = Jsoup.parseBodyFragment(html, baseUrl.orEmpty()),
                    resources = Resources(key),
                    legacy = true,
                ).text
                    .toString()
            } else {
                text
            }

        return NovelChapterDocument(
            key = key,
            revision = digest(revision),
            text = text,
            blocks = builder.blocks.toList(),
            anchors = builder.anchors.toMap(),
            resources = resources.descriptors.toMap(),
            flow = builder.documentFlow,
            offsets = NovelOffsetMap(legacy, text),
            footnotes =
                full
                    .select("[id]")
                    .asSequence()
                    .filter { isFootnote(it) && it.id() in builder.anchors }
                    .take(MAX_FOOTNOTES)
                    .associate { it.id() to it.text().take(MAX_FOOTNOTE_LENGTH) },
        )
    }

    private fun applyStyles(
        document: Document,
        pluginCss: NovelCss,
    ) {
        val css =
            NovelCss.parse(
                document
                    .select(STYLE)
                    .asSequence()
                    .take(16)
                    .joinToString("\n") { it.data().take(16_384) },
                384,
            )

        css.plus(pluginCss).apply(document = document, fonts = emptyMap(), maxElements = 16_000, readerColors = true)
    }

    private fun isFootnote(element: Element) =
        element.attr("role") == "doc-footnote" || element.attr("epub:type") in FOOTNOTE_TYPES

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
                val root = body.parent()?.let { contextOf(it, Context(), resources) } ?: Context()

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
        val hasReaderColors: Boolean = false,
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
        val isPreformatted: Boolean = false,
        val styles: List<Property> = emptyList(),
        val flow: DocumentFlow = DocumentFlow(),
        val semantic: List<BlockSemantic> = emptyList(),
        val background: Int? = null,
        val foreground: Int? = null,
    )

    private fun Context.computed(box: BoxStyle = BoxStyle()) =
        ComputedStyle(flow, box.copy(background = background, foreground = foreground))

    /** [isNested] builders read a table cell: a table inside it is read row by row. */
    private class Builder(
        private val resources: Resources,
        private val isLegacy: Boolean = false,
        private val isNested: Boolean = false,
    ) {
        val text = StringBuilder()
        val blocks = mutableListOf<NovelBlock>()
        val anchors = linkedMapOf<String, Int>()
        var hasChangedOffsets = false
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

            if (root != Context()) hasChangedOffsets = true

            if (isHidden(body) || body.parent()?.let { isHidden(it) } == true) {
                hasChangedOffsets = true

                return
            }

            body.parent()?.let(::anchor)
            anchor(body)
            walkChildren(body, root)
        }

        private fun anchor(element: Element) {
            val id = element.id().ifEmpty { element.attr("name").takeIf { element.normalName() == "a" }.orEmpty() }

            if (!isLegacy && id.isNotEmpty()) pendingAnchors.putIfAbsent(id, paragraph.length)
        }

        private fun commitAnchors(
            start: Int,
            leading: Int,
            length: Int,
        ) {
            pendingAnchors.forEach { (id, offset) ->
                anchors.putIfAbsent(id, start + (offset - leading).coerceIn(minimumValue = 0, maximumValue = length))
            }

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

            val isLegacyDropped = isHidden(element, true) || isAd(element, true)

            if (isHidden(element, isLegacy) || isAd(element, isLegacy)) {
                if (!isLegacy && !isLegacyDropped) hasChangedOffsets = true
                return
            }

            val isStyledLink = element.hasAttr(STYLE) && tag == "a"

            if (!isLegacy && (isLegacyDropped || isStyledLink)) hasChangedOffsets = true

            // The old renderer used a chapter-wide flag even for an inline writing mode.
            if (!isLegacy && tag == "a" && linkOf(element, false) != linkOf(element, true)) hasChangedOffsets = true
            val inherited =
                if (isLegacy) {
                    parent.copy(
                        styles = parent.styles + linkOf(element, isLegacy),
                    )
                } else {
                    contextOf(element, parent, resources)
                }

            if (!isLegacy && documentFlow.writingMode == WritingMode.HORIZONTAL &&
                inherited.flow.writingMode != WritingMode.HORIZONTAL
            ) {
                documentFlow = documentFlow.copy(writingMode = inherited.flow.writingMode)
            }

            if (tag in FLUSHING_TAGS) flush()
            if (tag != "img") anchor(element)
            if (!isLegacy && inherited.isPreformatted != parent.isPreformatted) hasChangedOffsets = true
            val context =
                when (tag) {
                    in HEADINGS -> inherited.copy(kind = NovelTextKind.HEADING, level = tag[1].digitToInt())
                    BLOCKQUOTE -> inherited.copy(kind = NovelTextKind.QUOTE)
                    "pre" -> inherited.copy(kind = NovelTextKind.PREFORMATTED, isPreformatted = true)
                    else -> inherited
                }

            when (tag) {
                "br" -> {
                    lineBreak(context)
                }

                "hr" -> {
                    addBlock(NovelRuleBlock(nextStart(), context.computed(), context.semantic))
                }

                "img" -> {
                    image(element, context)
                }

                "ruby" -> {
                    ruby(element, context)
                }

                "rt", "rp" -> {}

                "li" -> {
                    val list = element.parent()
                    val oldMarker = if (list?.normalName() == "ol") "${element.elementSiblingIndex() + 1}. " else "• "
                    val marker = if (isLegacy) BlockSemantic(tag = "li", marker = oldMarker) else listMarker(element)

                    if (marker.marker != oldMarker) hasChangedOffsets = true
                    val item = context.copy(semantic = context.semantic.dropLast(1) + marker)

                    appendText(marker.marker.orEmpty(), item)
                    walkChildren(element, item)
                    flush()
                }

                TABLE -> {
                    table(element, context)
                }

                "tr" -> {
                    // A table inside a table cell, or of one column, is read row by row.
                    val rowCells = element.children().filter { it.normalName() == "td" || it.normalName() == "th" }

                    for ((index, cell) in rowCells.withIndex()) {
                        if (!isLegacy && isHidden(cell)) {
                            hasChangedOffsets = true

                            continue
                        }

                        if (index > 0) appendText(" │ ", context)
                        anchor(cell)
                        val cellContext = if (isLegacy) context else contextOf(cell, context, resources)

                        walkChildren(cell, cellContext)
                    }

                    flush()
                }

                in BLOCKS, in HEADINGS, BLOCKQUOTE, "pre" -> {
                    block(element, context)
                }

                else -> {
                    walkChildren(element, context)
                }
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

            if (list?.normalName() != "ol") return BlockSemantic(tag = "li", marker = "• ", level = level)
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

            return BlockSemantic(
                tag = "li",
                marker = "$ordinal. ",
                level = level,
                ordinal = ordinal,
                markerType = markerType,
            )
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

            val visibleRows =
                if (isLegacy) {
                    rows
                } else {
                    rows.filterNot {
                        isHidden(it) || it.parent()?.let { group -> isHidden(group) } == true
                    }
                }

            val cells =
                visibleRows.map { row ->
                    row.children().filter { cell -> cell.normalName() in TABLE_CELLS && (isLegacy || !isHidden(cell)) }
                }

            if (visibleRows.size != rows.size ||
                cells.zip(visibleRows).any { (row, rowElement) ->
                    row.size != rowElement.children().count { it.normalName() in TABLE_CELLS }
                }
            ) {
                hasChangedOffsets = true
            }

            if (isNested || cells.maxOfOrNull { it.size }.let { it == null || it < 2 }) {
                block(element, context)

                return
            }

            element.children().find { it.normalName() == CAPTION }?.let { caption ->
                if (!isLegacy && isHidden(caption)) {
                    hasChangedOffsets = true
                } else {
                    anchor(caption)
                    block(caption, context.copy(align = NovelAlign.CENTER))
                }
            }

            val text = StringBuilder()
            val parsed = mutableListOf<List<NovelTableCell>>()
            val tableAnchors = linkedMapOf<String, Int>()
            val occupiedUntil = mutableMapOf<Int, Int>()

            for ((rowIndex, row) in cells.withIndex()) {
                val parsedRow =
                    row.map { cell ->
                        val rowElement = visibleRows[rowIndex]
                        val cellContext =
                            if (isLegacy) {
                                Context()
                            } else {
                                val group = rowElement.parent()?.takeUnless { it == element }
                                val groupContext = group?.let { contextOf(it, context, resources) } ?: context

                                contextOf(cell, contextOf(rowElement, groupContext, resources), resources)
                            }

                        val content =
                            Builder(resources, isLegacy, isNested = true).apply {
                                anchor(cell)
                                walkChildren(cell, cellContext)
                                flush()
                            }

                        if (content.hasChangedOffsets) hasChangedOffsets = true
                        val cellText = StringBuilder()
                        val cellSpans = mutableListOf<NovelSpan>()
                        val cellAnchors = linkedMapOf<String, Int>()

                        content.blocks.filterIsInstance<NovelTextBlock>().forEach { block ->
                            if (cellText.isNotEmpty()) cellText.append('\n')
                            val shift = cellText.length

                            cellText.append(block.text.replace(oldChar = '\t', newChar = ' '))
                            block.spans.forEach { cellSpans += it.copy(start = it.start + shift, end = it.end + shift) }
                            content.anchors.forEach { (id, offset) ->
                                if (offset in block.start..block.end) cellAnchors[id] = shift + offset - block.start
                            }
                        }

                        val isHeader = cell.normalName() == "th"

                        if (isHeader && cellText.isNotEmpty() && cellSpans.none { it.style == NovelStyle.BOLD }) {
                            cellSpans += NovelSpan(start = 0, end = cellText.length, style = NovelStyle.BOLD)
                        }

                        val align =
                            alignOf(cell)
                                ?: content.blocks
                                    .filterIsInstance<NovelTextBlock>()
                                    .firstOrNull()
                                    ?.run { align.takeIf { it != NovelAlign.START } }
                                ?: if (isHeader) NovelAlign.CENTER else NovelAlign.START
                        val block =
                            NovelTextBlock(
                                start = 0,
                                text = cellText.toString(),
                                spans = cellSpans,
                                align = align,
                                style = cellContext.computed(),
                                semantic = cellContext.semantic,
                            )

                        Triple(block, cell, cellAnchors)
                    }

                // Preserve the isLegacy tab and newline separators and omit rows without text.
                if (parsedRow.all { it.first.text.isEmpty() }) continue
                if (text.isNotEmpty()) text.append('\n')
                var column = 0

                parsed +=
                    parsedRow.mapIndexed { index, (block, cell, cellAnchors) ->
                        if (index > 0) text.append('\t')
                        val start = text.length

                        text.append(block.text)
                        cellAnchors.forEach { (id, offset) -> tableAnchors.putIfAbsent(id, start + offset) }
                        val rowSpan =
                            cell.attr("rowspan").toIntOrNull()?.coerceIn(minimumValue = 1, maximumValue = 1000) ?: 1
                        val columnSpan =
                            cell.attr("colspan").toIntOrNull()?.coerceIn(minimumValue = 1, maximumValue = 1000) ?: 1

                        while ((column until column + columnSpan).any { occupiedUntil[it] ?: 0 > rowIndex }) column++
                        val position = column

                        repeat(columnSpan) { occupiedUntil[column++] = rowIndex + rowSpan }
                        NovelTableCell(
                            block = block.copy(start = start),
                            isHeader = cell.normalName() == "th",
                            row = rowIndex,
                            column = position,
                            rowSpan = rowSpan,
                            columnSpan = columnSpan,
                        )
                    }
            }

            if (parsed.isEmpty()) return
            val start = nextStart()

            addBlock(
                NovelTableBlock(
                    start = start,
                    text = text.toString(),
                    rows = parsed,
                    style = context.computed(),
                    semantic = context.semantic,
                ),
            )
            tableAnchors.forEach { (id, offset) -> anchors.putIfAbsent(id, start + offset) }
        }

        private fun ruby(
            element: Element,
            context: Context,
        ) {
            val from = paragraph.length

            element.childNodes().forEach { child ->
                if (child !is Element || child.normalName() !in RUBY_ANNOTATIONS) walk(child, context)
            }

            val annotation = element.select("rt").joinToString("") { it.text() }.trim()

            if (annotation.isNotEmpty()) {
                addSpan(
                    from,
                    Property(NovelStyle.RUBY, annotation, InlinePayload.Ruby(annotation)),
                )
            }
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
                    val url = if (raw in resources.local) raw else element.absUrl(attribute).ifEmpty { raw }

                    url.takeIf { raw.isNotEmpty() && !raw.startsWith("data:image/gif") && isLoadable(url) }
                }

            if (source == null) {
                if (IMAGE_ATTRIBUTES.any { element.attr(it).isNotBlank() }) hasChangedOffsets = true
                return
            }

            flush()
            anchor(element)
            val size = BoxStyle(width = dimension(element, "width"), height = dimension(element, "height"))
            val key = resources.add(source, ResourceType.IMAGE, size)

            addBlock(
                NovelImageBlock(
                    start = nextStart(),
                    resource = key,
                    alt = element.attr("alt").trim().ifEmpty { null },
                    style = context.computed(size),
                    semantic = context.semantic,
                ),
            )
        }

        private fun isLoadable(url: String) =
            isLegacy || url in resources.local || url.toHttpUrlOrNull() != null || EMBEDDED_IMAGE.matches(url)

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

            if (context.isPreformatted) {
                if (paragraph.isEmpty()) this.context = context
                paragraph.append(if (isLegacy) raw.replace(oldChar = ' ', newChar = ' ') else raw)

                if (!isLegacy) hasChangedOffsets = true
            } else {
                for (char in raw) {
                    if (if (isLegacy) char.isWhitespace() else isHtmlSpace(char)) {
                        val last = paragraph.lastOrNull()

                        if (last != null && !isHtmlSpace(last)) paragraph.append(' ')
                    } else {
                        if (paragraph.isEmpty()) this.context = context
                        if (!isLegacy && char.isWhitespace()) hasChangedOffsets = true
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
            val span =
                NovelSpan(
                    start = from,
                    end = end,
                    style = property.style,
                    value = property.value,
                    payload = property.payload,
                    origin = property.origin,
                    flow = property.flow,
                )
            val adjacent = spans.indexOfLast { it.style == span.style }

            if (adjacent >= 0 && spans[adjacent].end == from && spans[adjacent].copy(start = from, end = end) == span) {
                spans[adjacent] = spans[adjacent].copy(end = end)
            } else {
                spans += span
            }
        }

        private fun trimTrailingSpaces() {
            if (context.isPreformatted) return
            while (paragraph.isNotEmpty() && paragraph.last() == ' ') paragraph.setLength(paragraph.length - 1)
        }

        /** Ends the paragraph being built, if it has any visible text. */
        fun flush() {
            val isPreformatted = context.isPreformatted
            var end = paragraph.length
            var start = 0

            if (isLegacy) {
                while (end > 0 && paragraph[end - 1].isWhitespace()) end--

                while (start < end &&
                    if (isPreformatted) paragraph[start] == '\n' else paragraph[start].isWhitespace()
                ) {
                    start++
                }
            } else if (!isPreformatted) {
                while (end > 0 && isHtmlSpace(paragraph[end - 1])) end--
                while (start < end && isHtmlSpace(paragraph[start])) start++
            }

            val body = paragraph.substring(start, end)
            val bodySpans =
                spans.mapNotNull { span ->
                    val s = (span.start - start).coerceIn(minimumValue = 0, maximumValue = body.length)
                    val e = (span.end - start).coerceIn(minimumValue = 0, maximumValue = body.length)

                    if (e > s) span.copy(start = s, end = e) else null
                }

            paragraph.setLength(0)
            spans.clear()
            val context = context

            this.context = Context()

            if (body.isEmpty() || body.all(Char::isWhitespace) || isNavigation(body, bodySpans)) return
            val align =
                if (context.align == NovelAlign.START &&
                    isSceneBreak(body)
                ) {
                    NovelAlign.CENTER
                } else {
                    context.align
                }

            commitAnchors(start = nextStart(), leading = start, length = body.length)
            addBlock(
                NovelTextBlock(
                    start = nextStart(),
                    text = body,
                    spans = bodySpans,
                    kind = context.kind,
                    level = context.level,
                    align = align,
                    style = context.computed(),
                    semantic = context.semantic,
                ),
            )
        }

        private fun nextStart() = if (blocks.isEmpty()) 0 else text.length + 1

        private fun addBlock(block: NovelBlock) {
            commitAnchors(start = block.start, leading = 0, length = block.length)

            if (blocks.isNotEmpty()) text.append('\n')

            when (block) {
                is NovelTextBlock -> text.append(block.text)
                is NovelTableBlock -> text.append(block.text)
                is NovelImageBlock, is NovelRuleBlock -> text.append(NovelImageBlock.OBJECT)
            }

            blocks += block
        }
    }

    private fun isHtmlSpace(char: Char) =
        char == ' ' || char == '\t' || char == '\n' || char == '\r' || char == '\u000c'

    private fun declarations(element: Element): Map<String, String> {
        val values = mutableMapOf<String, String>()
        val important = mutableSetOf<String>()

        element.attr(STYLE).split(';').forEach { declaration ->
            val property = declaration.substringBefore(':').trim().lowercase()
            val raw = declaration.substringAfter(':', "").trim().lowercase()
            val isImportant = raw.endsWith("!important")

            if (isImportant) important += property
            if (isImportant || property !in important) values[property] = raw.substringBefore('!').trim()
        }

        return values
    }

    private fun isHidden(
        element: Element,
        legacy: Boolean = false,
    ): Boolean {
        if (element.hasAttr("hidden")) return true

        return if (legacy) {
            val style = element.attr(STYLE).replace(oldValue = " ", newValue = "").lowercase()

            "display:none" in style || "visibility:hidden" in style
        } else {
            val css = declarations(element)

            css["display"] == "none" || css["visibility"] == "hidden"
        }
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
            CENTER -> NovelAlign.CENTER
            "right", "end" -> NovelAlign.END
            "justify" -> NovelAlign.JUSTIFY
            "left", "start" -> NovelAlign.START
            else -> if (element.normalName() == CENTER) NovelAlign.CENTER else null
        }

    private fun linkOf(
        element: Element,
        legacy: Boolean,
    ): List<Property> {
        if (element.normalName() != "a") return emptyList()
        val href = element.attr("href").trim()
        val url = element.absUrl("href").ifEmpty { href }
        val isRootRelative = element.baseUri().isEmpty() && href.startsWith('/')
        val target =
            when {
                href.isEmpty() || href.startsWith("javascript:", ignoreCase = true) -> {
                    null
                }

                href.startsWith('#') -> {
                    LinkTarget.Anchor(href.drop(1))
                }

                legacy || url.toHttpUrlOrNull() != null || isRootRelative -> {
                    LinkTarget
                        .External(url)
                }

                RELATIVE_LINK.matches(href) -> {
                    LinkTarget.Relative(href)
                }

                else -> {
                    null
                }
            }

        return if (target ==
            null
        ) {
            emptyList()
        } else {
            listOf(Property(NovelStyle.LINK, payload = InlinePayload.Link(target)))
        }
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
            val numeric = weight.toIntOrNull() ?: 0

            if (weight in FONT_WEIGHT_KEYWORDS || numeric in FONT_WEIGHTS) {
                override(NovelStyle.BOLD, weight == "bold" || weight == "bolder" || numeric >= BOLD_WEIGHT)
            }
        }

        css["font-style"]?.let { value ->
            if (value in FONT_STYLE_KEYWORDS ||
                value.startsWith("oblique")
            ) {
                override(NovelStyle.ITALIC, value != NORMAL)
            }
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
        val ratio = css["font-size"]?.takeIf { it.endsWith("em") }?.run { removeSuffix("em").toFloatOrNull() }

        if (ratio != null && ratio in FONT_SIZE_RATIOS && ratio != 1f) {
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
        val isPreformatted =
            when (css["white-space"]) {
                "pre", "pre-wrap", "break-spaces" -> true
                NORMAL, "nowrap" -> false
                else -> parent.isPreformatted
            }

        fun opaqueColor(property: String): Int? =
            css[property]
                ?.takeIf { it.startsWith("#") && it.length == HEX_COLOR_LENGTH }
                ?.substring(1)
                ?.toIntOrNull(HEX_RADIX)
                ?.or(0xFF000000.toInt())

        return parent.copy(
            align = alignOf(element, css) ?: parent.align,
            styles = styles,
            flow = flow,
            semantic = semantic,
            isPreformatted = isPreformatted,
            background = if (resources.hasReaderColors) opaqueColor("background-color") ?: parent.background else null,
            foreground = if (resources.hasReaderColors) opaqueColor("color") ?: parent.foreground else null,
        )
    }

    // Site links such as "Previous chapter | Next chapter" are not chapter text, so such a paragraph is dropped.
    private fun isNavigation(
        text: String,
        spans: List<NovelSpan>,
    ): Boolean {
        val links = spans.filter { it.style == NovelStyle.LINK }

        if (text.length > MAX_NAVIGATION_LENGTH || links.isEmpty()) return false
        val linked = BooleanArray(text.length)

        links.forEach { for (i in it.start until it.end) linked[i] = true }
        val isOnlyLinks = text.indices.all { linked[it] || !text[it].isLetterOrDigit() }

        return isOnlyLinks &&
            links.all { NAVIGATION.matches(text.substring(startIndex = it.start, endIndex = it.end)) }
    }

    private fun isSceneBreak(text: String) = text.length <= MAX_SCENE_BREAK_LENGTH && SCENE_BREAK.matches(text)
}
