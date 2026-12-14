package eu.kanade.tachiyomi.ui.reader.novel

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import android.text.style.ReplacementSpan
import eu.kanade.tachiyomi.novel.text.NovelVerticalText
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

// 8SIX -->

/**
 * A laid-out text block: a paragraph ([NovelTextLayout]) or a table ([NovelTableLayout]). Offsets are relative to the
 * block. "Lines" are the units a page may not split: text lines, or table rows.
 */
internal sealed interface NovelBlockLayout {
    val width: Int
    val height: Int
    val lineCount: Int

    /** The block's text, for accessibility. */
    val text: CharSequence

    /** About how much memory the layout holds, for the layout cache. */
    val estimatedBytes: Int

    /** Top of [line]; [lineCount] gives the bottom of the last line. */
    fun lineTop(line: Int): Int

    /** First character of [line]; [lineCount] gives the block's length. */
    fun lineStart(line: Int): Int

    fun lineForVertical(y: Int): Int

    fun lineForOffset(offset: Int): Int

    /** The character at [x], [y], looking only at lines [firstLine] until [endLine]. */
    fun offsetAt(
        x: Float,
        y: Float,
        firstLine: Int = 0,
        endLine: Int = lineCount,
    ): Int

    fun draw(canvas: Canvas)

    /** Draws [marks] (chapter offsets) behind the text; the block starts at [blockStart] in the chapter. */
    fun drawMarks(
        canvas: Canvas,
        blockStart: Int,
        marks: List<NovelReaderAdapter.Mark>,
        path: Path,
        paint: Paint,
    )
}

internal fun NovelBlockLayout.containsTextAt(
    x: Float,
    y: Float,
): Boolean {
    if (y < 0 || y >= height) return false
    if (this !is NovelTextLayout) return x >= 0 && x < width
    val line = layout.getLineForVertical(y.toInt())
    return x >= layout.getLineLeft(line) && x < layout.getLineRight(line)
}

/** A paragraph, heading, quote or preformatted block. */
internal class NovelTextLayout(
    val layout: StaticLayout,
) : NovelBlockLayout {
    override val width get() = layout.width
    override val height get() = layout.height
    override val lineCount get() = layout.lineCount
    override val text: CharSequence get() = layout.text
    override val estimatedBytes get() = estimate(layout)

    override fun lineTop(line: Int) = layout.getLineTop(line)

    override fun lineStart(line: Int) = layout.getLineStart(line)

    override fun lineForVertical(y: Int) = layout.getLineForVertical(y)

    override fun lineForOffset(offset: Int) = layout.getLineForOffset(offset.coerceIn(0, layout.text.length))

    override fun offsetAt(
        x: Float,
        y: Float,
        firstLine: Int,
        endLine: Int,
    ): Int {
        val line = layout.getLineForVertical(y.toInt().coerceAtLeast(0)).coerceIn(firstLine, (endLine - 1).coerceAtLeast(firstLine))
        return layout.getOffsetForHorizontal(line, x)
    }

    override fun draw(canvas: Canvas) = layout.draw(canvas)

    override fun drawMarks(
        canvas: Canvas,
        blockStart: Int,
        marks: List<NovelReaderAdapter.Mark>,
        path: Path,
        paint: Paint,
    ) = drawLayoutMarks(canvas, layout, blockStart, marks, path, paint)

    companion object {
        /** Text and spans (two bytes a character, plus span objects) and the per-line arrays of a layout. */
        fun estimate(layout: Layout): Int = OVERHEAD + layout.text.length * BYTES_PER_CHARACTER + layout.lineCount * BYTES_PER_LINE

        private const val OVERHEAD = 512
        private const val BYTES_PER_CHARACTER = 4
        private const val BYTES_PER_LINE = 64

        /** Draws [marks] (chapter offsets) behind [layout], which holds the text starting at [blockStart]. */
        fun drawLayoutMarks(
            canvas: Canvas,
            layout: Layout,
            blockStart: Int,
            marks: List<NovelReaderAdapter.Mark>,
            path: Path,
            paint: Paint,
        ) {
            marks.forEach { mark ->
                val start = (mark.start - blockStart).coerceIn(0, layout.text.length)
                val end = (mark.end - blockStart).coerceIn(0, layout.text.length)
                if (start >= end) return@forEach
                paint.color = mark.color
                layout.getSelectionPath(start, end, path)
                canvas.drawPath(path, paint)
            }
        }
    }
}

/**
 * A table: cells laid out in columns, rows one under another, with grid lines and a tinted background for header cells.
 * [columnX] has the left edge of each column plus the table's right edge; [rowTops] the top of each row plus the bottom.
 */
internal class NovelTableLayout(
    override val text: CharSequence,
    private val rows: List<List<Cell>>,
    private val rowTops: IntArray,
    private val rowStarts: IntArray,
    private val columnX: IntArray,
    private val padding: Int,
    private val border: Float,
    borderColor: Int,
    private val headerColor: Int,
) : NovelBlockLayout {
    /** A cell's layout; [start] is its offset in the table's text. */
    class Cell(
        val layout: StaticLayout,
        val start: Int,
        val column: Int,
        val header: Boolean,
    )

    private val linePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = border
        }
    private val fillPaint = Paint()
    private val rect = RectF()

    override val width get() = columnX.last()
    override val height get() = rowTops.last()
    override val estimatedBytes get() = rows.sumOf { row -> row.sumOf { NovelTextLayout.estimate(it.layout) } }
    override val lineCount get() = rows.size

    override fun lineTop(line: Int) = rowTops[line.coerceIn(0, rows.size)]

    override fun lineStart(line: Int) = rowStarts[line.coerceIn(0, rows.size)]

    override fun lineForVertical(y: Int) = lastAtMost(rowTops, y).coerceIn(0, (rows.size - 1).coerceAtLeast(0))

    override fun lineForOffset(offset: Int) = lastAtMost(rowStarts, offset).coerceIn(0, (rows.size - 1).coerceAtLeast(0))

    override fun offsetAt(
        x: Float,
        y: Float,
        firstLine: Int,
        endLine: Int,
    ): Int {
        val row = lineForVertical(y.toInt()).coerceIn(firstLine, (endLine - 1).coerceAtLeast(firstLine))
        val cells = rows.getOrNull(row) ?: return 0
        val cell =
            cells.firstOrNull { x < columnX[it.column + 1] } ?: cells.lastOrNull() ?: return rowStarts[row]
        val layout = cell.layout
        val line = layout.getLineForVertical((y - rowTops[row] - padding).toInt().coerceIn(0, layout.height))
        return cell.start + layout.getOffsetForHorizontal(line, x - columnX[cell.column] - padding)
    }

    override fun draw(canvas: Canvas) {
        rows.forEachIndexed { row, cells ->
            cells.forEach { cell ->
                if (cell.header) {
                    fillPaint.color = headerColor
                    rect.set(
                        columnX[cell.column].toFloat(),
                        rowTops[row].toFloat(),
                        columnX[cell.column + 1].toFloat(),
                        rowTops[row + 1].toFloat(),
                    )
                    canvas.drawRect(rect, fillPaint)
                }
                canvas.save()
                canvas.translate((columnX[cell.column] + padding).toFloat(), (rowTops[row] + padding).toFloat())
                cell.layout.draw(canvas)
                canvas.restore()
            }
        }
        val half = border / 2
        val right = width - half
        val bottom = height - half
        rowTops.forEachIndexed { index, top ->
            val y = if (index == rowTops.lastIndex) bottom else top + half
            canvas.drawLine(half, y, right, y, linePaint)
        }
        columnX.forEachIndexed { index, left ->
            val x = if (index == columnX.lastIndex) right else left + half
            canvas.drawLine(x, half, x, bottom, linePaint)
        }
    }

    override fun drawMarks(
        canvas: Canvas,
        blockStart: Int,
        marks: List<NovelReaderAdapter.Mark>,
        path: Path,
        paint: Paint,
    ) {
        if (marks.isEmpty()) return
        rows.forEachIndexed { row, cells ->
            cells.forEach { cell ->
                canvas.save()
                canvas.translate((columnX[cell.column] + padding).toFloat(), (rowTops[row] + padding).toFloat())
                NovelTextLayout.drawLayoutMarks(canvas, cell.layout, blockStart + cell.start, marks, path, paint)
                canvas.restore()
            }
        }
    }

    private fun lastAtMost(
        values: IntArray,
        value: Int,
    ): Int {
        var low = 0
        var high = values.lastIndex
        while (low < high) {
            val mid = (low + high + 1) ushr 1
            if (values[mid] <= value) low = mid else high = mid - 1
        }
        return low
    }

    companion object {
        /** Lays out [cells] (spanned text and whether it is a header, by row) in [width], using [layout] for each cell. */
        fun build(
            text: CharSequence,
            cells: List<List<Triple<CharSequence, Int, Boolean>>>,
            columnCount: Int,
            width: Int,
            paint: TextPaint,
            padding: Int,
            border: Float,
            borderColor: Int,
            headerColor: Int,
            layout: (text: CharSequence, cell: Int, width: Int) -> StaticLayout,
        ): NovelTableLayout {
            val minimum = IntArray(columnCount)
            val preferred = IntArray(columnCount)
            val breaks = java.text.BreakIterator.getLineInstance()
            cells.forEach { row ->
                row.forEachIndexed { column, (cellText, _, _) ->
                    preferred[column] = max(preferred[column], ceil(Layout.getDesiredWidth(cellText, paint)).toInt())
                    val plain = cellText.toString()
                    breaks.setText(plain)
                    var start = breaks.first()
                    var end = breaks.next()
                    while (end != java.text.BreakIterator.DONE) {
                        val word = ceil(Layout.getDesiredWidth(cellText, start, end, paint)).toInt()
                        minimum[column] = max(minimum[column], word)
                        start = end
                        end = breaks.next()
                    }
                }
            }
            val borderWidth = ceil(border).toInt()
            val spacing = 2 * padding + borderWidth
            val widths =
                eu.kanade.tachiyomi.novel.text.NovelTableColumns
                    .widths(minimum, preferred, width, spacing)
            val columnX = IntArray(columnCount + 1)
            for (column in 0 until columnCount) columnX[column + 1] = columnX[column] + widths[column] + spacing
            val rowTops = IntArray(cells.size + 1)
            val rowStarts = IntArray(cells.size + 1)
            var cellIndex = 0
            val rows =
                cells.mapIndexed { row, rowCells ->
                    val laidOut =
                        rowCells.mapIndexed { column, (cellText, start, header) ->
                            Cell(layout(cellText, cellIndex++, widths[column].coerceAtLeast(1)), start, column, header)
                        }
                    rowStarts[row] = laidOut.firstOrNull()?.start ?: 0
                    rowTops[row + 1] = rowTops[row] + (laidOut.maxOfOrNull { it.layout.height } ?: 0) + 2 * padding + borderWidth
                    laidOut
                }
            rowStarts[cells.size] = text.length
            return NovelTableLayout(text, rows, rowTops, rowStarts, columnX, padding, border, borderColor, headerColor)
        }
    }
}

/** Draws [text] upright in a cell of [size] starting at [x] on [baseline], for vertical writing drawn rotated. */
private fun drawUpright(
    canvas: Canvas,
    text: String,
    x: Float,
    baseline: Float,
    size: Float,
    paint: Paint,
) {
    val metrics = paint.fontMetrics
    val centerX = x + size / 2
    val centerY = baseline + (metrics.ascent + metrics.descent) / 2
    canvas.save()
    canvas.rotate(-90f, centerX, centerY)
    canvas.drawText(text, centerX - paint.measureText(text) / 2, centerY - (metrics.ascent + metrics.descent) / 2, paint)
    canvas.restore()
}

/** Characters of [text] mapped to their vertical forms, one string per code point. */
private fun verticalCharacters(text: CharSequence): List<String> {
    val result = mutableListOf<String>()
    var index = 0
    while (index < text.length) {
        val codePoint = Character.codePointAt(text, index)
        val count = Character.charCount(codePoint)
        result += if (count == 1) NovelVerticalText.verticalForm(text[index]).toString() else text.substring(index, index + count)
        index += count
    }
    return result
}

/**
 * One character of vertical writing that stands upright (kanji, kana, fullwidth punctuation). The text is laid out
 * horizontally and drawn turned 90° clockwise; this span turns its character back, in a square cell one em wide.
 */
class NovelUprightSpan : ReplacementSpan() {
    override fun getSize(
        paint: Paint,
        text: CharSequence,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?,
    ): Int {
        if (fm != null) paint.getFontMetricsInt(fm)
        return paint.textSize.roundToInt()
    }

    override fun draw(
        canvas: Canvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint,
    ) {
        val character = verticalCharacters(text.subSequence(start, end)).firstOrNull() ?: return
        drawUpright(canvas, character, x, y.toFloat(), paint.textSize, paint)
    }
}

/**
 * Ruby: the base text with its [annotation] in small type above it (to its right in vertical writing). The line holding
 * it grows by the annotation's height.
 */
class NovelRubySpan(
    private val annotation: String,
    private val vertical: Boolean,
) : ReplacementSpan() {
    private val rubyPaint = TextPaint()

    private fun prepare(paint: Paint) {
        rubyPaint.set(paint)
        rubyPaint.textSize = paint.textSize * RUBY_SIZE
    }

    private fun widthOf(
        text: CharSequence,
        paint: Paint,
    ): Float = if (vertical) verticalCharacters(text).size * paint.textSize else paint.measureText(text, 0, text.length)

    override fun getSize(
        paint: Paint,
        text: CharSequence,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?,
    ): Int {
        prepare(paint)
        if (fm != null) {
            paint.getFontMetricsInt(fm)
            val rubyHeight = ceil(rubyPaint.descent() - rubyPaint.ascent()).toInt()
            fm.ascent -= rubyHeight
            fm.top -= rubyHeight
        }
        return ceil(max(widthOf(text.subSequence(start, end), paint), widthOf(annotation, rubyPaint))).toInt()
    }

    override fun draw(
        canvas: Canvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint,
    ) {
        prepare(paint)
        val base = text.subSequence(start, end)
        val width = max(widthOf(base, paint), widthOf(annotation, rubyPaint))
        val rubyBaseline = y + paint.ascent() - rubyPaint.descent()
        if (vertical) {
            draw(canvas, base, x + (width - widthOf(base, paint)) / 2, y.toFloat(), paint)
            draw(canvas, annotation, x + (width - widthOf(annotation, rubyPaint)) / 2, rubyBaseline, rubyPaint)
        } else {
            canvas.drawText(base, 0, base.length, x + (width - widthOf(base, paint)) / 2, y.toFloat(), paint)
            canvas.drawText(annotation, x + (width - widthOf(annotation, rubyPaint)) / 2, rubyBaseline, rubyPaint)
        }
    }

    /** Vertical writing: each character upright in its own cell. */
    private fun draw(
        canvas: Canvas,
        text: CharSequence,
        x: Float,
        baseline: Float,
        paint: Paint,
    ) {
        verticalCharacters(text).forEachIndexed { index, character ->
            drawUpright(canvas, character, x + index * paint.textSize, baseline, paint.textSize, paint)
        }
    }

    private companion object {
        const val RUBY_SIZE = 0.5f
    }
}

/** Text in a font embedded in the book, keeping the bold or italic style set by other spans. */
class NovelFontSpan(
    private val typeface: Typeface,
) : MetricAffectingSpan() {
    override fun updateMeasureState(paint: TextPaint) = apply(paint)

    override fun updateDrawState(paint: TextPaint) = apply(paint)

    private fun apply(paint: TextPaint) {
        val style = paint.typeface?.style ?: Typeface.NORMAL
        paint.typeface = Typeface.create(typeface, style)
    }
}
// 8SIX <--
