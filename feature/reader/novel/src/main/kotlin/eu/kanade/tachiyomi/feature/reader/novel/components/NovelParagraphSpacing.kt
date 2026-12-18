package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.em

/**
 * Compose has no space between paragraphs, so each break newline starts the next paragraph and draws as a line of its
 * own, shrunk to [spacingTenths] tenths of the text size. The text keeps every character, so offsets do not move, and
 * the first-line indent still lands on the text line after it. [lineHeightTenths] is the style's line height, which
 * that line is measured with.
 */
internal fun AnnotatedString.withParagraphSpacing(
    breaks: List<Int>,
    spacingTenths: Int,
    lineHeightTenths: Int,
): AnnotatedString {
    val valid =
        breaks
            .asSequence()
            .filter { index -> index in 1 until length && this[index] == '\n' }
            .distinct()
            .sorted()
            .toList()

    if (spacingTenths <= 0 || lineHeightTenths <= 0 || valid.isEmpty()) return this

    // The line is lineHeight em tall, so this scale leaves spacing tenths of the text size.
    val scale = spacingTenths.toFloat() / lineHeightTenths
    val gap = SpanStyle(fontSize = scale.em)
    val starts = listOf(0) + valid
    val ends = valid + length

    return buildAnnotatedString {
        append(this@withParagraphSpacing)
        starts.zip(ends).forEach { (start, end) -> addStyle(style = ParagraphStyle(), start = start, end = end) }
        valid.forEach { index -> addStyle(style = gap, start = index, end = index + 1) }
    }
}
