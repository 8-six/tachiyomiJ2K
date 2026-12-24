package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.text.NovelTableBlock
import eu.kanade.tachiyomi.feature.reader.novel.state.placedTable

const val NOVEL_TABLE_TAG = "novel_table"

private const val TABLE_ID_PREFIX = "novel-table:"

// A site that lays a whole chapter out in a table gets it as plain text: one grid that tall cannot be laid out.
private const val MAX_GRID_LENGTH = 20_000

// Under the tallest height, 262,142 pixels, that a layout can hold.
private const val MAX_GRID_HEIGHT = 200_000
private const val BORDER_ALPHA = 0.3f
private const val HEADER_ALPHA = 0.06f
private val CellPadding = 6.dp

private val BorderWidth = 1.dp

internal fun tableContentId(start: Int): String = "$TABLE_ID_PREFIX$start"

/** The tables of [document] that the chapter text draws as grids, by the offset where each starts. */
internal fun NovelChapterDocument.gridTables(): List<NovelTableBlock> =
    blocks
        .filterIsInstance<NovelTableBlock>()
        .filter { table -> table.rows.isNotEmpty() && table.length in 1..MAX_GRID_LENGTH }

/** Whether [offset] falls inside one of the grid tables of this document. */
internal fun NovelChapterDocument?.hasTableAt(offset: Int): Boolean =
    this?.gridTables().orEmpty().any { table -> offset - table.start in 0 until table.length }

/**
 * [text] with the line breaks between table rows turned into spaces. A table stands in the chapter text as one
 * placeholder over all of its characters, and a line break inside a placeholder would repeat it on every row.
 */
internal fun String.withoutTableBreaks(document: NovelChapterDocument?): String {
    val tables = document?.gridTables().orEmpty()

    return if (tables.isEmpty()) {
        this
    } else {
        val chars = toCharArray()

        tables.forEach { table ->
            for (index in table.start until minOf(a = table.start + table.length, b = chars.size)) {
                if (chars[index] == '\n') chars[index] = ' '
            }
        }

        String(chars)
    }
}

/**
 * The decorated chapter [text] with no styles inside its grid tables, for the chapter's own layout. Android measures
 * a placeholder once for each styled run it covers, so a bold header or a link inside a table would give the table
 * one full-width placeholder per run, each on its own line. The cells draw from the styled text instead.
 */
internal fun AnnotatedString.withPlainTables(document: NovelChapterDocument?): AnnotatedString {
    val tables = document?.gridTables().orEmpty().filter { table -> table.start < length }

    return if (tables.isEmpty()) {
        this
    } else {
        buildAnnotatedString {
            var from = 0

            tables.forEach { table ->
                val end = minOf(a = table.start + table.length, b = this@withPlainTables.length)

                // An empty cut would keep a table's annotation as an empty placeholder that is never laid out.
                if (table.start >
                    from
                ) {
                    append(this@withPlainTables.subSequence(startIndex = from, endIndex = table.start))
                }

                append(this@withPlainTables.text.substring(startIndex = table.start, endIndex = end))
                addStringAnnotation(
                    tag = INLINE_CONTENT_TAG,
                    annotation = tableContentId(table.start),
                    start = table.start,
                    end = end,
                )
                from = end
            }

            if (this@withPlainTables.length >
                from
            ) {
                append(this@withPlainTables.subSequence(startIndex = from, endIndex = this@withPlainTables.length))
            }
        }
    }
}

/**
 * The table layouts of [document], measured from the chapter's decorated [text] at [lineWidth] pixels, by the offset
 * where each table starts. The paged mode places and splits the rows of these grids; the scroll mode draws them
 * through their inline placeholders.
 */
@Composable
internal fun rememberDrawnTables(
    document: NovelChapterDocument?,
    text: AnnotatedString,
    style: TextStyle,
    lineWidth: Int,
): NovelDrawnTables {
    val tables = remember(document) { document?.gridTables().orEmpty() }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // The color is drawn, not measured, so a theme change keeps the measured grids.
    val measured = remember(style) { style.copy(color = Color.Unspecified) }

    return remember(tables, text, measured, lineWidth, density) {
        val spacing = with(density) { (CellPadding * 2).roundToPx() }

        NovelDrawnTables(
            tables =
                tables.associate { table ->
                    val metrics = NovelMeasuredCells(table = table, text = text, style = measured, measurer = measurer)
                    val geometry =
                        placedTable(table = table, metrics = metrics, available = lineWidth, spacing = spacing)
                    val drawn =
                        NovelDrawnTable(
                            table = table,
                            geometry = geometry,
                            layouts = metrics.layouts,
                            spacing = spacing,
                        )

                    table.start to drawn
                },
        )
    }
}

/** One inline placeholder for each grid of [drawnTables], a line wide and as tall as the grid. */
@Composable
internal fun rememberInlineTableContents(
    drawnTables: NovelDrawnTables,
    lineWidth: Int,
    color: Color,
    gestures: NovelTableGestures,
): Map<String, InlineTextContent> {
    val density = LocalDensity.current

    return remember(drawnTables, lineWidth, color, gestures, density) {
        drawnTables.tables.entries.associate { (start, drawn) ->
            tableContentId(start) to
                tableInlineContent(
                    drawn = drawn,
                    lineWidth = lineWidth,
                    color = color,
                    gestures = gestures,
                    density = density,
                )
        }
    }
}

/**
 * One placeholder for each table of [document], as wide as the line and as tall as its grid, which draws the cells
 * from [text], the chapter's decorated text, so highlights, matches and links show in them. A tap or long press on a
 * cell reports the offset of the chapter text under it through [onTap] and [onLongPress] and [onDrag].
 */
@Composable
internal fun rememberInlineTables(
    document: NovelChapterDocument?,
    text: AnnotatedString,
    style: TextStyle,
    lineWidth: Int,
    gestures: NovelTableGestures,
): Map<String, InlineTextContent> {
    val drawn = rememberDrawnTables(document = document, text = text, style = style, lineWidth = lineWidth)

    return rememberInlineTableContents(
        drawnTables = drawn,
        lineWidth = lineWidth,
        color = style.color,
        gestures = gestures,
    )
}

private fun tableInlineContent(
    drawn: NovelDrawnTable,
    lineWidth: Int,
    color: Color,
    gestures: NovelTableGestures,
    density: Density,
): InlineTextContent {
    val placeholder =
        with(density) {
            Placeholder(
                width = lineWidth.toSp(),
                height =
                    drawn.geometry.height
                        .coerceAtMost(MAX_GRID_HEIGHT)
                        .toSp(),
                placeholderVerticalAlign = PlaceholderVerticalAlign.Top,
            )
        }

    return InlineTextContent(placeholder = placeholder) {
        TableGrid(
            drawn = drawn,
            color = color,
            gestures = gestures,
            sliceTop = 0f,
            sliceBottom = drawn.geometry.height.toFloat(),
        )
    }
}

/** The grid of [drawn], or only the rows between [sliceTop] and [sliceBottom], in table pixels. */
@Composable
internal fun TableGrid(
    drawn: NovelDrawnTable,
    color: Color,
    gestures: NovelTableGestures,
    sliceTop: Float,
    sliceBottom: Float,
) {
    val tapping =
        Modifier.pointerInput(drawn, gestures, sliceTop) {
            detectTapGestures { position ->
                drawn.offsetAt(Offset(x = position.x, y = position.y + sliceTop))?.let(gestures.onTap)
            }
        }

    val selecting =
        Modifier.pointerInput(drawn, gestures, sliceTop) {
            detectDragGesturesAfterLongPress(
                onDragStart = { position ->
                    drawn.offsetAt(Offset(x = position.x, y = position.y + sliceTop))?.let(gestures.onLongPress)
                },
                onDrag = { change, _ ->
                    drawn
                        .offsetAt(Offset(x = change.position.x, y = change.position.y + sliceTop))
                        ?.let(gestures.onDrag)
                },
            )
        }

    Canvas(
        modifier =
            Modifier
                .fillMaxSize()
                .testTag(NOVEL_TABLE_TAG)
                .semantics { text = AnnotatedString(drawn.textIn(top = sliceTop, bottom = sliceBottom)) }
                .then(tapping)
                .then(selecting),
    ) {
        drawTable(drawn = drawn, color = color, sliceTop = sliceTop, sliceBottom = sliceBottom)
    }
}

private fun DrawScope.drawTable(
    drawn: NovelDrawnTable,
    color: Color,
    sliceTop: Float,
    sliceBottom: Float,
) {
    val border = color.copy(alpha = BORDER_ALPHA)
    val stroke = Stroke(width = BorderWidth.toPx())
    val inset = drawn.spacing / 2f

    for (box in drawn.geometry.boxes) {
        if (box.y + box.height <= sliceTop || box.y >= sliceBottom) continue

        val topLeft = Offset(x = box.x.toFloat(), y = box.y - sliceTop)
        val size = Size(width = box.width.toFloat(), height = box.height.toFloat())

        if (box.cell.isHeader) drawRect(color = color.copy(alpha = HEADER_ALPHA), topLeft = topLeft, size = size)
        drawRect(color = border, topLeft = topLeft, size = size, style = stroke)
        drawn.layouts[box.cell]?.let { layout ->
            drawText(
                textLayoutResult = layout,
                color = color,
                topLeft = Offset(x = box.x + inset, y = box.y - sliceTop + inset),
            )
        }
    }
}
