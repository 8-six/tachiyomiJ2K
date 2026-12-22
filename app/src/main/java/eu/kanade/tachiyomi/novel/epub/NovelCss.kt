package eu.kanade.tachiyomi.novel.epub

import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.util.Locale

// 8SIX -->

/**
 * A minimal CSS engine for EPUB sections. It parses the stylesheets a book links or embeds, computes the cascade for
 * every element (specificity, then source order, then the inline `style` attribute) and writes back only the styles the
 * novel reader understands, as a normalized `style` attribute. Inherited styles are not computed, apart from the
 * writing mode declared on `html`, which is copied to `body` (see [apply]).
 */
class NovelCss private constructor(
    private val rules: List<Rule>,
    /** The `@font-face` faces declared in this sheet, in source order. */
    val fontFaces: List<FontFace>,
) {
    /** A face declared by `@font-face`: [family] unquoted, [src] the first `url(...)` of its `src` declaration. */
    data class FontFace(
        val family: String,
        val src: String,
    )

    private data class Compound(
        val tag: String?,
        val classes: List<String>,
        val id: String?,
    ) {
        fun matches(element: Element): Boolean {
            if (tag != null && tag != "*" && !element.tagName().equals(tag, ignoreCase = true)) return false
            if (id != null && element.id() != id) return false
            if (classes.isNotEmpty() && !classes.all { it in element.classNames() }) return false
            return true
        }
    }

    private data class Selector(
        val compounds: List<Compound>,
        /** The combinator before each compound except the first: `' '` for descendant, `'>'` for child. */
        val combinators: List<Char>,
        val ids: Int,
        val classes: Int,
        val tags: Int,
    ) {
        fun matches(element: Element): Boolean {
            if (!compounds.last().matches(element)) return false
            if (compounds.size == 1) return true
            val ancestors = element.parents().asReversed()
            val matched = BooleanArray(compounds.size)
            val parentMatched = BooleanArray(compounds.size)
            for (ancestor in ancestors) {
                for (index in compounds.indices.reversed()) {
                    val previous =
                        index == 0 ||
                            if (combinators[index - 1] == '>') {
                                parentMatched[index - 1]
                            } else {
                                matched[index - 1]
                            }
                    parentMatched[index] = previous && compounds[index].matches(ancestor)
                    matched[index] = matched[index] || parentMatched[index]
                }
            }
            val previous = compounds.lastIndex - 1
            return if (combinators.last() == '>') parentMatched[previous] else matched[previous]
        }
    }

    private data class Rule(
        val selector: Selector,
        val order: Int,
        val declarations: Map<String, String>,
    )

    /** This sheet followed by [other]: at equal specificity, the rules of [other] win. */
    fun plus(other: NovelCss): NovelCss {
        val offset = (rules.maxOfOrNull { it.order } ?: -1) + 1
        return NovelCss(
            rules = rules + other.rules.map { it.copy(order = it.order + offset) },
            fontFaces = fontFaces + other.fontFaces,
        )
    }

    /**
     * Replaces the `style` attribute of every element of [document] (including `html` and `body`) with the styles the
     * novel reader understands, computed from the matching rules and the element's own inline style. Supported:
     * `font-weight:bold`, `font-style:italic`, `text-decoration:underline` and/or `line-through`, `text-align`, `vertical-align:super|sub`,
     * `display:none`, `font-size:<ratio>em`, `font-family:monospace` and `writing-mode:vertical-rl|vertical-lr`.
     * When a declared `font-family` resolves through [fonts] (lowercase family to file URI), the element gets a
     * `data-novel-font` attribute instead. A writing mode declared on `html` is copied to `body`.
     */
    fun apply(
        document: Document,
        fonts: Map<String, String>,
        maxElements: Int = Int.MAX_VALUE,
        readerColors: Boolean = false,
    ) {
        val fontMap = fonts.entries.associate { (family, uri) -> unquote(family.trim()).lowercase() to uri }
        var htmlWritingMode: String? = null
        var bodyElement: Element? = null
        var bodyWritingMode: String? = null
        val rulesInOrder = rules.sortedWith(compareBy({ it.selector.ids }, { it.selector.classes }, { it.selector.tags }, { it.order }))
        document.allElements.asSequence().take(maxElements).forEach { element ->
            val cascaded = linkedMapOf<String, String>()
            val important = mutableSetOf<String>()
            val lastSet = mutableMapOf<String, Int>()
            var sequence = 0

            fun applyDeclaration(
                property: String,
                value: String,
            ) {
                val priority = IMPORTANT.containsMatchIn(value)
                if (!priority && property in important) return
                if (priority) important.add(property)
                cascaded[property] = if (priority) IMPORTANT.replace(value, "") else value
                lastSet[property] = sequence++
            }
            rulesInOrder.forEach { rule ->
                if (rule.selector.matches(element)) rule.declarations.forEach(::applyDeclaration)
            }
            parseDeclarations(element.attr("style")).forEach(::applyDeclaration)

            element.removeAttr("data-novel-font")
            val emitted = mutableListOf<Pair<String, String>>()
            if (readerColors) {
                val background = cascaded["background-color"] ?: cascaded["background"]
                background?.let(::opaqueColor)?.let { emitted += "background-color" to it }
                cascaded["color"]?.let(::opaqueColor)?.let { emitted += "color" to it }
            }

            if (isBoldWeight(cascaded["font-weight"].orEmpty())) emitted += "font-weight" to "bold"

            val styleToken = firstToken(cascaded["font-style"])
            if (styleToken == "italic" || styleToken == "oblique") emitted += "font-style" to "italic"

            val decorationProperty =
                listOf("text-decoration", "text-decoration-line")
                    .filter { it in cascaded }
                    .maxByOrNull { lastSet[it] ?: -1 }
            if (decorationProperty != null) {
                val tokens =
                    cascaded[decorationProperty]
                        .orEmpty()
                        .lowercase()
                        .split(Regex("\\s+"))
                        .toSet()
                val parts = mutableListOf<String>()
                if ("underline" in tokens) parts += "underline"
                if ("line-through" in tokens) parts += "line-through"
                if (parts.isNotEmpty()) emitted += "text-decoration" to parts.joinToString(" ")
            }

            val align =
                when (firstToken(cascaded["text-align"])) {
                    "left", "start" -> "left"
                    "right", "end" -> "right"
                    "center" -> "center"
                    "justify" -> "justify"
                    else -> null
                }
            if (align != null) emitted += "text-align" to align

            val vertical =
                when (firstToken(cascaded["vertical-align"])) {
                    "super", "superscript" -> "super"
                    "sub", "subscript" -> "sub"
                    else -> null
                }
            if (vertical != null) emitted += "vertical-align" to vertical

            if (firstToken(cascaded["display"]) == "none") emitted += "display" to "none"

            fontSizeRatio(cascaded["font-size"])?.let { ratio -> emitted += "font-size" to "${ratio}em" }

            var resolvedFont: String? = null
            val familyValue = cascaded["font-family"]
            if (familyValue != null) {
                for (family in splitFontFamilies(familyValue)) {
                    val key = unquote(family.trim()).lowercase()
                    if (key.isEmpty()) continue
                    if (key == "monospace") {
                        emitted += "font-family" to "monospace"
                        break
                    }
                    val uri = fontMap[key]
                    if (uri != null) {
                        resolvedFont = uri
                        break
                    }
                }
            }

            val writingMode = normalizeWritingMode(cascaded["writing-mode"])
            if (writingMode != null) emitted += "writing-mode" to writingMode

            val styleValue = emitted.joinToString("") { (property, value) -> "$property:$value;" }
            if (styleValue.isEmpty()) element.removeAttr("style") else element.attr("style", styleValue)
            if (resolvedFont != null) element.attr("data-novel-font", resolvedFont)

            when (element.tagName().lowercase()) {
                "html" -> htmlWritingMode = writingMode
                "body" -> {
                    bodyElement = element
                    bodyWritingMode = writingMode
                }
            }
        }
        val body = bodyElement ?: document.body()
        val effectiveWritingMode = bodyWritingMode ?: htmlWritingMode
        if (body != null && effectiveWritingMode != null && bodyWritingMode == null) {
            val current = body.attr("style")
            val updated =
                when {
                    current.isEmpty() -> "writing-mode:$effectiveWritingMode;"
                    current.endsWith(";") -> "${current}writing-mode:$effectiveWritingMode;"
                    else -> "$current;writing-mode:$effectiveWritingMode;"
                }
            body.attr("style", updated)
        }
    }

    companion object {
        private val COMMENT = Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL)
        private val UNTERMINATED_COMMENT = Regex("/\\*.*", RegexOption.DOT_MATCHES_ALL)
        private val IMPORTANT = Regex("\\s*!\\s*important\\s*$", RegexOption.IGNORE_CASE)
        private val RGB = Regex("""rgb\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*\)""", RegexOption.IGNORE_CASE)
        private val FONT_SRC = Regex("""url\(\s*(?:"([^"]*)"|'([^']*)'|([^)]*?))\s*\)""", RegexOption.IGNORE_CASE)
        private val MEDIA_KEPT = Regex("\\b(screen|all)\\b")
        private val FONT_SIZE_VALUE = Regex("(\\d+(?:\\.\\d+)?|\\.\\d+)(em|rem|%|px|pt)")
        private val WHITESPACE = Regex("\\s+")

        private fun opaqueColor(value: String): String? {
            val token = value.trim().lowercase()
            if (token.startsWith('#')) {
                val hex = token.drop(1)
                if (hex.length !in setOf(3, 6) || hex.toIntOrNull(16) == null) return null
                return if (hex.length == 6) token else "#" + hex.map { "$it$it" }.joinToString("")
            }
            val rgb =
                RGB
                    .matchEntire(token)
                    ?.groupValues
                    ?.drop(1)
                    ?.map { it.toInt() }
            if (rgb != null && rgb.all { it in 0..255 }) return "#" + rgb.joinToString("") { it.toString(16).padStart(2, '0') }
            return when (token) {
                "white" -> "#ffffff"
                "black" -> "#000000"
                "red" -> "#ff0000"
                "blue" -> "#0000ff"
                "yellow" -> "#ffff00"
                "green" -> "#008000"
                else -> null
            }
        }

        private val FONT_SIZE_KEYWORDS =
            mapOf(
                "smaller" to 0.85,
                "larger" to 1.2,
                "xx-small" to 0.6,
                "x-small" to 0.75,
                "small" to 0.85,
                "medium" to 1.0,
                "large" to 1.2,
                "x-large" to 1.5,
                "xx-large" to 2.0,
            )

        private class Accumulator(
            val limit: Int,
        ) {
            val rules = mutableListOf<Rule>()
            val fontFaces = mutableListOf<FontFace>()
            var order = 0
        }

        /**
         * Parses [css]. Comments and `@import` are dropped; `@media` blocks are kept only when the query is for
         * `screen` or `all` (or empty); `@font-face` blocks are collected in [fontFaces]. Selectors with
         * pseudo-classes or attribute selectors are skipped.
         */
        fun parse(
            css: String,
            limit: Int = 4_096,
        ): NovelCss {
            val accumulator = Accumulator(limit)
            parseInto(stripComments(css), accumulator, depth = 0)
            return NovelCss(accumulator.rules.toList(), accumulator.fontFaces.toList())
        }

        private fun parseInto(
            css: String,
            accumulator: Accumulator,
            depth: Int,
        ) {
            var i = 0
            while (i < css.length && accumulator.rules.size < accumulator.limit) {
                while (i < css.length && (css[i].isWhitespace() || css[i] == ';' || css[i] == '}')) i++
                if (i >= css.length) break
                if (css[i] == '@') {
                    var nameEnd = i + 1
                    while (nameEnd < css.length && (css[nameEnd].isLetter() || css[nameEnd] == '-')) nameEnd++
                    val name = css.substring(i + 1, nameEnd).lowercase()
                    var preludeEnd = nameEnd
                    while (preludeEnd < css.length && css[preludeEnd] != ';' && css[preludeEnd] != '{') preludeEnd++
                    if (preludeEnd >= css.length) break
                    if (css[preludeEnd] == ';') {
                        i = preludeEnd + 1
                        continue
                    }
                    val close = findMatchingBrace(css, preludeEnd)
                    if (close < 0) break
                    val block = css.substring(preludeEnd + 1, close)
                    when (name) {
                        "font-face" -> parseFontFace(block)?.let { accumulator.fontFaces += it }
                        "media" -> if (depth < 8 && keepMedia(css.substring(nameEnd, preludeEnd))) parseInto(block, accumulator, depth + 1)
                        else -> Unit
                    }
                    i = close + 1
                } else {
                    var brace = i
                    while (brace < css.length && css[brace] != '{' && css[brace] != ';' && css[brace] != '}') brace++
                    if (brace >= css.length) break
                    if (css[brace] != '{') {
                        i = brace + 1
                        continue
                    }
                    val selectorText = css.substring(i, brace).trim()
                    val close = findMatchingBrace(css, brace)
                    if (close < 0) break
                    val declarations = parseDeclarations(css.substring(brace + 1, close))
                    selectorText.split(',').asSequence().take(accumulator.limit - accumulator.rules.size).forEach { part ->
                        parseSelector(part.trim())?.let { selector ->
                            accumulator.rules += Rule(selector, accumulator.order++, declarations)
                        }
                    }
                    i = close + 1
                }
            }
        }

        private fun parseFontFace(block: String): FontFace? {
            val declarations = parseDeclarations(block)
            val family = declarations["font-family"]?.let { unquote(it.trim()) }?.trim().orEmpty()
            if (family.isEmpty()) return null
            val match = FONT_SRC.find(declarations["src"].orEmpty()) ?: return null
            val src =
                match.groupValues
                    .drop(1)
                    .firstOrNull { it.isNotBlank() }
                    ?.trim() ?: return null
            return FontFace(family, src)
        }

        private fun parseDeclarations(body: String): Map<String, String> {
            val result = linkedMapOf<String, String>()
            splitDeclarations(body).forEach { part ->
                val colon = part.indexOf(':')
                if (colon < 0) return@forEach
                var property = part.substring(0, colon).trim().lowercase()
                if (
                    property == "-epub-writing-mode" ||
                    property == "-webkit-writing-mode" ||
                    property == "epub-writing-mode"
                ) {
                    property = "writing-mode"
                }
                val value = part.substring(colon + 1).trim()
                if (property.isNotEmpty() &&
                    value.isNotEmpty() &&
                    (IMPORTANT.containsMatchIn(value) || !IMPORTANT.containsMatchIn(result[property].orEmpty()))
                ) {
                    result[property] = value
                }
            }
            return result
        }

        private fun splitDeclarations(body: String): List<String> {
            val parts = mutableListOf<String>()
            val current = StringBuilder()
            var depth = 0
            var quote: Char? = null
            var escaped = false
            body.forEach { char ->
                when {
                    escaped -> {
                        current.append(char)
                        escaped = false
                    }
                    quote != null -> {
                        current.append(char)
                        if (char == '\\') {
                            escaped = true
                        } else if (char == quote) {
                            quote = null
                        }
                    }
                    char == '"' || char == '\'' -> {
                        quote = char
                        current.append(char)
                    }
                    char == '(' -> {
                        depth++
                        current.append(char)
                    }
                    char == ')' -> {
                        if (depth > 0) depth--
                        current.append(char)
                    }
                    char == ';' && depth == 0 -> {
                        parts += current.toString()
                        current.setLength(0)
                    }
                    else -> current.append(char)
                }
            }
            if (current.isNotBlank()) parts += current.toString()
            return parts
        }

        private fun parseSelector(text: String): Selector? {
            if (text.isEmpty()) return null
            if (text.any { it == ':' || it == '[' || it == ']' || it == '(' || it == ')' || it == '+' || it == '~' || it == '|' }) {
                return null
            }
            val tokens = text.replace(">", " > ").split(WHITESPACE).filter { it.isNotEmpty() }
            if (tokens.isEmpty() || tokens.size > 16) return null
            val compounds = mutableListOf<Compound>()
            val combinators = mutableListOf<Char>()
            var childPending = false
            var expectCompound = true
            for (token in tokens) {
                if (token == ">") {
                    if (expectCompound) return null
                    childPending = true
                    expectCompound = true
                } else {
                    val compound = parseCompound(token) ?: return null
                    if (compounds.isNotEmpty()) combinators += if (childPending) '>' else ' '
                    compounds += compound
                    childPending = false
                    expectCompound = false
                }
            }
            if (expectCompound || compounds.isEmpty()) return null
            return Selector(
                compounds = compounds,
                combinators = combinators,
                ids = compounds.count { it.id != null },
                classes = compounds.sumOf { it.classes.size },
                tags = compounds.count { it.tag != null && it.tag != "*" },
            )
        }

        private fun parseCompound(token: String): Compound? {
            if (token.isEmpty()) return null
            var tag: String? = null
            var index = 0
            val classes = mutableListOf<String>()
            var id: String? = null
            if (token[0] == '*') {
                tag = "*"
                index = 1
            } else if (token[0].isLetter()) {
                while (index < token.length && isIdentChar(token[index])) index++
                tag = token.substring(0, index).lowercase()
            } else if (token[0] != '.' && token[0] != '#') {
                return null
            }
            while (index < token.length) {
                val marker = token[index]
                if (marker != '.' && marker != '#') return null
                val start = index + 1
                var end = start
                while (end < token.length && isIdentChar(token[end])) end++
                if (end == start) return null
                val name = token.substring(start, end)
                if (marker == '.') {
                    classes += name
                } else {
                    if (id != null && id != name) return null
                    id = name
                }
                index = end
            }
            return Compound(tag, classes, id)
        }

        private fun isIdentChar(char: Char): Boolean = char.isLetterOrDigit() || char == '-' || char == '_' || char.code >= 128

        private fun stripComments(css: String): String {
            val withoutComments = COMMENT.replace(css, " ")
            return UNTERMINATED_COMMENT.replace(withoutComments, " ")
        }

        private fun findMatchingBrace(
            css: String,
            open: Int,
        ): Int {
            var depth = 0
            var quote: Char? = null
            var escaped = false
            for (i in open until css.length) {
                val char = css[i]
                when {
                    escaped -> escaped = false
                    quote != null ->
                        if (char == '\\') {
                            escaped = true
                        } else if (char == quote) {
                            quote = null
                        }
                    char == '"' || char == '\'' -> quote = char
                    char == '{' -> depth++
                    char == '}' -> {
                        depth--
                        if (depth == 0) return i
                    }
                }
            }
            return -1
        }

        private fun keepMedia(prelude: String): Boolean {
            val query = prelude.trim().lowercase()
            if (query.isEmpty()) return true
            return MEDIA_KEPT.containsMatchIn(query)
        }

        private fun firstToken(raw: String?): String? =
            raw
                ?.trim()
                ?.lowercase()
                ?.split(WHITESPACE)
                ?.firstOrNull()
                ?.takeIf { it.isNotEmpty() }

        private fun isBoldWeight(raw: String): Boolean {
            val token = firstToken(raw) ?: return false
            return token == "bold" || token == "bolder" || token.toIntOrNull()?.let { it in 600..900 } == true
        }

        private fun normalizeWritingMode(raw: String?): String? {
            val token = firstToken(raw) ?: return null
            return token.takeIf { it == "vertical-rl" || it == "vertical-lr" }
        }

        private fun fontSizeRatio(raw: String?): String? {
            val value = firstToken(raw) ?: return null
            val ratio =
                FONT_SIZE_KEYWORDS[value] ?: run {
                    val match = FONT_SIZE_VALUE.matchEntire(value) ?: return null
                    val number = match.groupValues[1].toDoubleOrNull() ?: return null
                    when (match.groupValues[2]) {
                        "%" -> number / 100.0
                        "px" -> number / 16.0
                        "pt" -> number / 12.0
                        "em", "rem" -> number
                        else -> return null
                    }
                }
            val formatted = String.format(Locale.US, "%.2f", ratio.coerceIn(0.5, 2.5)).trimEnd('0').trimEnd('.')
            return formatted.takeIf { it.isNotEmpty() && it != "1" }
        }

        private fun splitFontFamilies(raw: String): List<String> {
            val result = mutableListOf<String>()
            val current = StringBuilder()
            var quote: Char? = null
            var escaped = false
            raw.forEach { char ->
                when {
                    escaped -> {
                        current.append(char)
                        escaped = false
                    }
                    quote != null -> {
                        current.append(char)
                        if (char == '\\') {
                            escaped = true
                        } else if (char == quote) {
                            quote = null
                        }
                    }
                    char == '"' || char == '\'' -> {
                        quote = char
                        current.append(char)
                    }
                    char == ',' -> {
                        result += current.toString()
                        current.setLength(0)
                    }
                    else -> current.append(char)
                }
            }
            result += current.toString()
            return result
        }

        private fun unquote(value: String): String {
            val trimmed = value.trim()
            val quoted =
                trimmed.length >= 2 &&
                    ((trimmed.first() == '"' && trimmed.last() == '"') || (trimmed.first() == '\'' && trimmed.last() == '\''))
            return if (quoted) trimmed.substring(1, trimmed.lastIndex).trim() else trimmed
        }
    }
}
// 8SIX <--
