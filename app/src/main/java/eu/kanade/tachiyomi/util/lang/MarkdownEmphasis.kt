package eu.kanade.tachiyomi.util.lang

// 8SIX -->

private val paragraphBreak = Regex("\\n[ \\t]*\\n")
private val starRun = Regex("(?<!\\\\)\\*{1,3}")

/**
 * Markdown emphasis cannot span paragraphs, so a description such as `*"Line one"\n\n"Line two"*` is shown
 * with literal asterisks. This closes emphasis left open at the end of a paragraph and reopens it at the
 * start of the next one. Text whose delimiters never close is returned unchanged.
 */
fun String.emphasisAcrossParagraphs(): String {
    if ('*' !in this || !paragraphBreak.containsMatchIn(this)) return this
    val separators = paragraphBreak.findAll(this).map { it.value }.toList()
    val paragraphs = split(paragraphBreak)
    val out = StringBuilder()
    var open = emptyList<String>()
    var changed = false
    paragraphs.forEachIndexed { index, paragraph ->
        val stack = open.toMutableList()
        starRun.findAll(paragraph).forEach { match ->
            if (isListBullet(paragraph, match.range) || isSpaced(paragraph, match.range)) return@forEach
            if (stack.lastOrNull() == match.value) stack.removeAt(stack.lastIndex) else stack.add(match.value)
        }
        val body = paragraph.trim()
        val lead = paragraph.substring(0, paragraph.indexOf(body.firstOrNull() ?: ' ').coerceAtLeast(0))
        val trail = paragraph.substring(lead.length + body.length)
        out.append(lead)
        if (open.isNotEmpty() && body.isNotEmpty()) {
            out.append(open.joinToString(""))
            changed = true
        }
        out.append(body)
        if (stack.isNotEmpty() && body.isNotEmpty() && index < paragraphs.lastIndex) {
            out.append(stack.asReversed().joinToString(""))
            changed = true
        }
        out.append(trail)
        if (index < separators.size) out.append(separators[index])
        open = stack
    }
    return if (open.isEmpty() && changed) out.toString() else this
}

private fun isListBullet(
    text: String,
    range: IntRange,
): Boolean {
    val lineStart = text.lastIndexOf('\n', range.first - 1) + 1
    return text.substring(lineStart, range.first).isBlank() &&
        range.last - range.first == 0 &&
        text.getOrNull(range.last + 1)?.isWhitespace() == true
}

private fun isSpaced(
    text: String,
    range: IntRange,
): Boolean {
    val before = text.getOrNull(range.first - 1)
    val after = text.getOrNull(range.last + 1)
    return (before == null || before.isWhitespace()) && (after == null || after.isWhitespace())
}
// 8SIX <--
