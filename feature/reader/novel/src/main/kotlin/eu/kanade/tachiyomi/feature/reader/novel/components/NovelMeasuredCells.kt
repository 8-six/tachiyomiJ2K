package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.Constraints
import eu.kanade.tachiyomi.core.novel.text.NovelAlign
import eu.kanade.tachiyomi.core.novel.text.NovelTableBlock
import eu.kanade.tachiyomi.core.novel.text.NovelTableCell
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelCellMetrics
import kotlin.math.ceil

/**
 * Measures each cell's slice of the chapter text once for its intrinsic widths, and once more at the width the grid
 * gives it; [layouts] keeps that last layout for drawing and taps.
 */
internal class NovelMeasuredCells(
    private val table: NovelTableBlock,
    private val text: AnnotatedString,
    style: TextStyle,
    private val measurer: TextMeasurer,
) : NovelCellMetrics {
    // A cell is its own small paragraph: the reader's first-line indent and justification would look broken there.
    private val cellStyle = style.copy(textIndent = TextIndent.None)
    private val unwrapped = mutableMapOf<NovelTableCell, TextLayoutResult>()
    val layouts = mutableMapOf<NovelTableCell, TextLayoutResult>()

    override fun minimumWidth(cell: NovelTableCell): Int =
        ceil(unwrapped(cell).multiParagraph.intrinsics.minIntrinsicWidth).toInt()

    override fun preferredWidth(cell: NovelTableCell): Int =
        ceil(unwrapped(cell).multiParagraph.intrinsics.maxIntrinsicWidth).toInt()

    override fun height(
        cell: NovelTableCell,
        width: Int,
    ): Int {
        val layout =
            measurer.measure(
                text = cellText(cell),
                style = cellStyle.copy(textAlign = cell.block.align.textAlign()),
                constraints = Constraints(maxWidth = width.coerceAtLeast(1)),
            )

        layouts[cell] = layout

        return layout.size.height
    }

    private fun unwrapped(cell: NovelTableCell): TextLayoutResult =
        unwrapped.getOrPut(cell) { measurer.measure(text = cellText(cell), style = cellStyle) }

    private fun cellText(cell: NovelTableCell): AnnotatedString {
        val start = (table.start + cell.block.start).coerceIn(minimumValue = 0, maximumValue = text.length)
        val end = (start + cell.block.length).coerceIn(minimumValue = start, maximumValue = text.length)

        return text.subSequence(startIndex = start, endIndex = end)
    }
}

internal fun NovelAlign.textAlign(): TextAlign =
    when (this) {
        NovelAlign.START -> TextAlign.Start
        NovelAlign.CENTER -> TextAlign.Center
        NovelAlign.END -> TextAlign.End
        NovelAlign.JUSTIFY -> TextAlign.Justify
    }
