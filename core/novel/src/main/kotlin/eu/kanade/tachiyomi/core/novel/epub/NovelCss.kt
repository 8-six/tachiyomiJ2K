@file:Suppress(
    "CognitiveComplexMethod",
    "CyclomaticComplexMethod",
    "LongMethod",
    "LoopWithTooManyJumpStatements",
    "ReturnCount",
    "TooManyFunctions",
) // Single-pass CSS scanners and the cascade ported from J2K; splitting them scatters one state machine.

package eu.kanade.tachiyomi.core.novel.epub

import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.util.Locale

/**
 * A minimal CSS engine for EPUB sections. It parses the stylesheets a book links or embeds, computes the cascade for
 * every element (specificity, then source order, then the inline `style` attribute) and writes back only the styles
 * the novel reader understands, as a normalized `style` attribute. Inherited styles are not computed, apart from the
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
    )

    private data class Selector(
        val compounds: List<Compound>,
        /** The combinator before each compound except the first: `' '` for descendant, `'>'` for child. */
        val combinators: List<Char>,
        val ids: Int,
        val classes: Int,
        val tags: Int,
    )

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
     * `font-weight:bold`, `font-style:italic`, `text-decoration:underline` and/or `line-through`, `text-align`,
     * `vertical-align:super|sub`, `display:none`, `font-size:<ratio>em`, `font-family:monospace` and
     * `writing-mode:vertical-rl|vertical-lr`.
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
        val rulesInOrder =
            rules
                .sortedWith(compareBy({ it.selector.ids }, { it.selector.classes }, { it.selector.tags }, { it.order }))

        document.allElements.asSequence().take(maxElements).forEach { element ->
            val cascaded = linkedMapOf<String, String>()
            val important = mutableSetOf<String>()
            val lastSet = mutableMapOf<String, Int>()
            var sequence = 0

            fun applyDeclaration(
                property: String,
                value: String,
            ) {
                val isImportant = IMPORTANT.containsMatchIn(value)

                if (!isImportant && property in important) return
                if (isImportant) important.add(property)
                cascaded[property] = if (isImportant) IMPORTANT.replace(input = value, replacement = "") else value
                lastSet[property] = sequence++
            }

            rulesInOrder.forEach { rule ->
                if (rule.selector.matches(element)) rule.declarations.forEach(::applyDeclaration)
            }

            parseDeclarations(element.attr(STYLE)).forEach(::applyDeclaration)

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

            // The first family that is monospace or an embedded font wins; other families fall back to the reader's.
            val fontKey =
                cascaded[FONT_FAMILY]?.let { value ->
                    splitFontFamilies(value)
                        .asSequence()
                        .map { unquote(it.trim()).lowercase() }
                        .firstOrNull { it.isNotEmpty() && (it == MONOSPACE || it in fontMap) }
                }

            if (fontKey == MONOSPACE) emitted += FONT_FAMILY to MONOSPACE
            val resolvedFont = fontKey?.takeIf { it != MONOSPACE }?.let(fontMap::get)
            val writingMode = normalizeWritingMode(cascaded[WRITING_MODE])

            if (writingMode != null) emitted += WRITING_MODE to writingMode

            val styleValue = emitted.joinToString("") { (property, value) -> "$property:$value;" }

            if (styleValue.isEmpty()) element.removeAttr(STYLE) else element.attr(STYLE, styleValue)
            if (resolvedFont != null) element.attr("data-novel-font", resolvedFont)

            when (element.tagName().lowercase()) {
                "html" -> {
                    htmlWritingMode = writingMode
                }

                "body" -> {
                    bodyElement = element
                    bodyWritingMode = writingMode
                }
            }
        }

        val body = bodyElement ?: document.body()
        val effectiveWritingMode = bodyWritingMode ?: htmlWritingMode

        if (effectiveWritingMode != null && bodyWritingMode == null) {
            val current = body.attr(STYLE)
            val updated =
                when {
                    current.isEmpty() -> "writing-mode:$effectiveWritingMode;"
                    current.endsWith(";") -> "${current}writing-mode:$effectiveWritingMode;"
                    else -> "$current;writing-mode:$effectiveWritingMode;"
                }

            body.attr(STYLE, updated)
        }
    }

    private fun Compound.matches(element: Element): Boolean =
        (tag == null || tag == "*" || element.tagName().equals(tag, ignoreCase = true)) &&
            (id == null || element.id() == id) &&
            classes.all { it in element.classNames() }

    private fun Selector.matches(element: Element): Boolean =
        compounds.last().matches(element) && (compounds.size == 1 || matchesAncestors(element))

    private fun Selector.matchesAncestors(element: Element): Boolean {
        val ancestors = element.parents().asReversed()
        val matched = BooleanArray(compounds.size)
        val parentMatched = BooleanArray(compounds.size)

        for (ancestor in ancestors) {
            for (index in compounds.indices.reversed()) {
                val isPreviousMatched =
                    index == 0 ||
                        if (combinators[index - 1] == '>') {
                            parentMatched[index - 1]
                        } else {
                            matched[index - 1]
                        }

                parentMatched[index] = isPreviousMatched && compounds[index].matches(ancestor)
                matched[index] = matched[index] || parentMatched[index]
            }
        }

        val previous = compounds.lastIndex - 1

        return if (combinators.last() == '>') parentMatched[previous] else matched[previous]
    }

    companion object {
        private val COMMENT = Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL)
        private val UNTERMINATED_COMMENT = Regex("/\\*.*", RegexOption.DOT_MATCHES_ALL)
        private val IMPORTANT = Regex("""\s*!\s*important\s*$""", RegexOption.IGNORE_CASE)
        private val RGB = Regex("""rgb\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*\)""", RegexOption.IGNORE_CASE)
        private val FONT_SRC = Regex("""url\(\s*(?:"([^"]*)"|'([^']*)'|([^)]*?))\s*\)""", RegexOption.IGNORE_CASE)
        private val MEDIA_KEPT = Regex("\\b(screen|all)\\b")
        private val FONT_SIZE_VALUE = Regex("""(\d+(?:\.\d+)?|\.\d+)(em|rem|%|px|pt)""")
        private val WHITESPACE = Regex("\\s+")

        private const val STYLE = "style"
        private const val FONT_FAMILY = "font-family"
        private const val MONOSPACE = "monospace"
        private const val WRITING_MODE = "writing-mode"
        private const val HEX_RADIX = 16
        private const val SHORT_HEX_LENGTH = 3
        private const val LONG_HEX_LENGTH = 6
        private const val MAX_MEDIA_DEPTH = 8
        private const val MAX_SELECTOR_TOKENS = 16
        private const val FIRST_NON_ASCII = 128
        private const val UNSUPPORTED_SELECTOR_CHARS = ":[]()+~|"
        private const val QUOTES = "\"'"

        private val COLOR_CHANNEL = 0..255
        private val BOLD_WEIGHTS = 600..900
        private val WRITING_MODE_ALIASES = setOf("-epub-writing-mode", "-webkit-writing-mode", "epub-writing-mode")

        private val NAMED_COLORS =
            mapOf(
                "white" to "#ffffff",
                "black" to "#000000",
                "red" to "#ff0000",
                "blue" to "#0000ff",
                "yellow" to "#ffff00",
                "green" to "#008000",
            )

        private val FONT_SIZE_UNIT_DIVISORS =
            mapOf(
                "%" to 100.0,
                "px" to 16.0,
                "pt" to 12.0,
                "em" to 1.0,
                "rem" to 1.0,
            )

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

        private fun opaqueColor(value: String): String? {
            val token = value.trim().lowercase()

            return if (token.startsWith('#')) hexColor(token) else rgbColor(token) ?: NAMED_COLORS[token]
        }

        private fun hexColor(token: String): String? {
            val hex = token.drop(1)

            return when {
                hex.length != SHORT_HEX_LENGTH && hex.length != LONG_HEX_LENGTH -> null
                hex.toIntOrNull(HEX_RADIX) == null -> null
                hex.length == LONG_HEX_LENGTH -> token
                else -> "#" + hex.map { "$it$it" }.joinToString("")
            }
        }

        private fun rgbColor(token: String): String? {
            val channels = RGB.matchEntire(token)?.run { groupValues.drop(1).map { it.toInt() } }

            return if (channels != null && channels.all { it in COLOR_CHANNEL }) {
                "#" + channels.joinToString("") { it.toString(HEX_RADIX).padStart(2, '0') }
            } else {
                null
            }
        }

        private class Accumulator(
            val limit: Int,
        ) {
            val rules = mutableListOf<Rule>()
            val fontFaces = mutableListOf<FontFace>()
            private var order = 0

            fun addRule(
                selector: Selector,
                declarations: Map<String, String>,
            ) {
                rules += Rule(selector, order++, declarations)
            }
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
                while (i < css.length && (css[i].isWhitespace() || css[i] in ";}")) i++
                if (i >= css.length) break

                if (css[i] == '@') {
                    var nameEnd = i + 1

                    while (nameEnd < css.length && (css[nameEnd].isLetter() || css[nameEnd] == '-')) nameEnd++
                    val name = css.substring(startIndex = i + 1, endIndex = nameEnd).lowercase()
                    var preludeEnd = nameEnd

                    while (preludeEnd < css.length && css[preludeEnd] != ';' && css[preludeEnd] != '{') preludeEnd++
                    if (preludeEnd >= css.length) break

                    if (css[preludeEnd] == ';') {
                        i = preludeEnd + 1
                        continue
                    }

                    val close = findMatchingBrace(css, preludeEnd)

                    if (close < 0) break
                    val block = css.substring(startIndex = preludeEnd + 1, endIndex = close)

                    when (name) {
                        "font-face" -> {
                            parseFontFace(block)?.let { accumulator.fontFaces += it }
                        }

                        "media" -> {
                            if (depth < MAX_MEDIA_DEPTH &&
                                keepMedia(css.substring(startIndex = nameEnd, endIndex = preludeEnd))
                            ) {
                                parseInto(block, accumulator, depth + 1)
                            }
                        }

                        else -> {}
                    }

                    i = close + 1
                } else {
                    var brace = i

                    while (brace < css.length && css[brace] !in "{;}") brace++
                    if (brace >= css.length) break

                    if (css[brace] != '{') {
                        i = brace + 1
                        continue
                    }

                    val selectorText = css.substring(startIndex = i, endIndex = brace).trim()
                    val close = findMatchingBrace(css, brace)

                    if (close < 0) break
                    val declarations = parseDeclarations(css.substring(startIndex = brace + 1, endIndex = close))

                    val room = accumulator.limit - accumulator.rules.size

                    selectorText.split(',').asSequence().take(room).forEach { part ->
                        parseSelector(part.trim())?.let { selector ->
                            accumulator.addRule(selector, declarations)
                        }
                    }

                    i = close + 1
                }
            }
        }

        private fun parseFontFace(block: String): FontFace? {
            val declarations = parseDeclarations(block)
            val family = declarations[FONT_FAMILY]?.let { unquote(it.trim()).trim() }.orEmpty()
            val src =
                FONT_SRC.find(declarations["src"].orEmpty())?.run {
                    groupValues.drop(1).firstOrNull { it.isNotBlank() }?.trim()
                }

            return if (family.isNotEmpty() && src != null) FontFace(family, src) else null
        }

        private fun parseDeclarations(body: String): Map<String, String> {
            val result = linkedMapOf<String, String>()

            for (part in splitDeclarations(body)) {
                val colon = part.indexOf(':')

                if (colon < 0) continue
                val name = part.substring(startIndex = 0, endIndex = colon).trim().lowercase()
                val property = if (name in WRITING_MODE_ALIASES) WRITING_MODE else name
                val value = part.substring(colon + 1).trim()
                val isKept = IMPORTANT.containsMatchIn(value) || !IMPORTANT.containsMatchIn(result[property].orEmpty())

                if (property.isNotEmpty() && value.isNotEmpty() && isKept) result[property] = value
            }

            return result
        }

        private fun splitDeclarations(body: String): List<String> {
            val parts = mutableListOf<String>()
            val current = StringBuilder()
            var depth = 0
            var quote: Char? = null
            var isEscaped = false

            body.forEach { char ->
                when {
                    isEscaped -> {
                        current.append(char)
                        isEscaped = false
                    }

                    quote != null -> {
                        current.append(char)

                        if (char == '\\') {
                            isEscaped = true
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

                    else -> {
                        current.append(char)
                    }
                }
            }

            if (current.isNotBlank()) parts += current.toString()
            return parts
        }

        private fun parseSelector(text: String): Selector? {
            if (text.isEmpty()) return null

            if (text.any { it in UNSUPPORTED_SELECTOR_CHARS }) return null

            val tokens = text.replace(oldValue = ">", newValue = " > ").split(WHITESPACE).filter { it.isNotEmpty() }

            if (tokens.isEmpty() || tokens.size > MAX_SELECTOR_TOKENS) return null
            val compounds = mutableListOf<Compound>()
            val combinators = mutableListOf<Char>()
            var isChildPending = false
            var isCompoundExpected = true

            for (token in tokens) {
                if (token == ">") {
                    if (isCompoundExpected) return null
                    isChildPending = true
                    isCompoundExpected = true
                } else {
                    val compound = parseCompound(token) ?: return null

                    if (compounds.isNotEmpty()) combinators += if (isChildPending) '>' else ' '
                    compounds += compound
                    isChildPending = false
                    isCompoundExpected = false
                }
            }

            if (isCompoundExpected || compounds.isEmpty()) return null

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
                tag = token.substring(startIndex = 0, endIndex = index).lowercase()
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
                val name = token.substring(startIndex = start, endIndex = end)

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

        private fun isIdentChar(char: Char): Boolean =
            char.isLetterOrDigit() || char == '-' || char == '_' || char.code >= FIRST_NON_ASCII

        private fun stripComments(css: String): String {
            val withoutComments = COMMENT.replace(input = css, replacement = " ")

            return UNTERMINATED_COMMENT.replace(input = withoutComments, replacement = " ")
        }

        private fun findMatchingBrace(
            css: String,
            open: Int,
        ): Int {
            var depth = 0
            var quote: Char? = null
            var isEscaped = false

            for (i in open until css.length) {
                val char = css[i]

                when {
                    isEscaped -> {
                        isEscaped = false
                    }

                    quote != null -> {
                        if (char == '\\') {
                            isEscaped = true
                        } else if (char == quote) {
                            quote = null
                        }
                    }

                    char == '"' || char == '\'' -> {
                        quote = char
                    }

                    char == '{' -> {
                        depth++
                    }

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

            return token == "bold" || token == "bolder" || token.toIntOrNull()?.let { it in BOLD_WEIGHTS } == true
        }

        private fun normalizeWritingMode(raw: String?): String? {
            val token = firstToken(raw) ?: return null

            return token.takeIf { it == "vertical-rl" || it == "vertical-lr" }
        }

        private fun fontSizeRatio(raw: String?): String? =
            firstToken(raw)?.let { value -> FONT_SIZE_KEYWORDS[value] ?: lengthRatio(value) }?.let(::formatRatio)

        private fun lengthRatio(value: String): Double? {
            val (number, unit) = FONT_SIZE_VALUE.matchEntire(value)?.destructured ?: return null
            val amount = number.toDoubleOrNull()
            val divisor = FONT_SIZE_UNIT_DIVISORS[unit]

            return if (amount != null && divisor != null) amount / divisor else null
        }

        private fun formatRatio(ratio: Double): String? =
            String
                .format(Locale.US, "%.2f", ratio.coerceIn(minimumValue = 0.5, maximumValue = 2.5))
                .trimEnd('0')
                .trimEnd('.')
                .takeIf { it.isNotEmpty() && it != "1" }

        private fun splitFontFamilies(raw: String): List<String> {
            val result = mutableListOf<String>()
            val current = StringBuilder()
            var quote: Char? = null
            var isEscaped = false

            raw.forEach { char ->
                when {
                    isEscaped -> {
                        current.append(char)
                        isEscaped = false
                    }

                    quote != null -> {
                        current.append(char)

                        if (char == '\\') {
                            isEscaped = true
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

                    else -> {
                        current.append(char)
                    }
                }
            }

            result += current.toString()

            return result
        }

        private fun unquote(value: String): String {
            val trimmed = value.trim()
            val isQuoted = trimmed.length >= 2 && trimmed.first() == trimmed.last() && trimmed.first() in QUOTES

            return if (isQuoted) trimmed.substring(startIndex = 1, endIndex = trimmed.lastIndex).trim() else trimmed
        }
    }
}
