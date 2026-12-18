package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.TextLayoutResult
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelLine
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPage
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPaginator

/** The inline illustrations and table grids of a paged chapter, with the box each takes in its layout. */
@Immutable
internal data class PagedContent(
    val blocks: List<PagedBlock>,
) {
    @Immutable
    data class PagedBlock(
        val id: String,
        val offset: Int,
        val rect: Rect,
        val image: InlineTextContent? = null,
        val table: NovelDrawnTable? = null,
    )
}

/** The laid-out lines of this chapter layout, with their character ranges and vertical bands. */
internal fun TextLayoutResult.novelLines(): List<NovelLine> {
    val text = layoutInput.text.text

    return List(lineCount) { line ->
        val start = getLineStart(line)
        val end = getLineEnd(line)

        NovelLine(
            start = start,
            end = end,
            top = getLineTop(line),
            bottom = getLineBottom(line),
            isBlank = text.subSequence(startIndex = start, endIndex = end).isBlank(),
        )
    }.filter { line -> line.end > line.start }
}

/** The ranges of [text] that become placeholders, in the order they were measured. */
internal fun inlinePlaceholders(
    text: AnnotatedString,
    inlineContent: Map<String, InlineTextContent>,
): List<Pair<String, AnnotatedString.Range<Placeholder>>> =
    text
        .getStringAnnotations(tag = INLINE_CONTENT_TAG, start = 0, end = text.length)
        .sortedBy { range -> range.start }
        .mapNotNull { range ->
            inlineContent[range.item]?.let { content ->
                range.item to AnnotatedString.Range(item = content.placeholder, start = range.start, end = range.end)
            }
        }

/** The placeholders of [annotations] placed at the boxes the measured [layout] gave them. */
internal fun pagedContent(
    layout: TextLayoutResult,
    annotations: List<Pair<String, AnnotatedString.Range<Placeholder>>>,
    images: Map<String, InlineTextContent>,
    tables: NovelDrawnTables,
): PagedContent {
    val rects = layout.placeholderRects
    val blocks = mutableListOf<PagedContent.PagedBlock>()

    for (index in annotations.indices) {
        val (id, range) = annotations[index]
        val rect = rects.getOrNull(index) ?: continue
        val drawnTable = tables.tables[range.start]

        if (drawnTable != null) {
            blocks +=
                PagedContent.PagedBlock(
                    id = id,
                    offset = range.start,
                    rect = rect,
                    table = drawnTable,
                )
        } else {
            images[id]?.let { image ->
                blocks += PagedContent.PagedBlock(id = id, offset = range.start, rect = rect, image = image)
            }
        }
    }

    return PagedContent(blocks = blocks)
}

/** The images of this content as pagination spans, leaving the tables to [tableSpans]. */
internal fun PagedContent.imageSpans(tables: NovelDrawnTables): List<NovelPaginator.ImageSpan> =
    blocks
        .filter { block -> block.offset !in tables.tables }
        .map { block ->
            NovelPaginator.ImageSpan(
                start = block.offset,
                end = block.offset + 1,
                top = block.rect.top,
                bottom = block.rect.bottom,
            )
        }

/** The rows of each table of [tables] at its placeholder's box, in chapter offsets and layout pixels. */
internal fun PagedContent.tableSpans(tables: NovelDrawnTables): List<NovelPaginator.TableSpan> {
    val spans = mutableListOf<NovelPaginator.TableSpan>()

    tables.tables.forEach { (start, drawn) ->
        val block = blocks.firstOrNull { placed -> placed.offset == start }
        val tops = drawn.geometry.rowTops
        val table = drawn.table

        if (block != null && tops.size == table.rows.size + 1) {
            val rows =
                table.rows.mapIndexed { index, cells ->
                    val rowStart = cells.minOf { cell -> cell.block.start }
                    val rowEnd = cells.maxOf { cell -> cell.block.start + cell.block.length }
                    val rowTop = tops[index]
                    val rowBottom = tops[index + 1]
                    val cuts = rowCuts(drawn = drawn, top = rowTop, bottom = rowBottom)

                    NovelPaginator.TableRowSpan(
                        start = table.start + rowStart,
                        end = table.start + rowEnd,
                        top = block.rect.top + rowTop,
                        bottom = block.rect.top + rowBottom,
                        cuts = cuts.map { cut -> block.rect.top + cut },
                    )
                }

            spans += NovelPaginator.TableSpan(rows = rows)
        }
    }

    return spans
}

private fun rowCuts(
    drawn: NovelDrawnTable,
    top: Int,
    bottom: Int,
): List<Float> {
    val inset = drawn.spacing / 2f
    val cuts = sortedSetOf<Float>()

    for (box in drawn.geometry.boxes) {
        val layout = drawn.layouts[box.cell]

        if (layout != null && box.y < bottom && box.y + box.height > top) {
            for (line in 0 until layout.lineCount) {
                val cut = box.y + inset + layout.getLineBottom(line)

                if (cut > top && cut <= bottom - drawn.spacing) cuts += cut
            }
        }
    }

    return cuts.toList()
}

/** The pages of [layout] with its illustrations and tables split across them. */
internal fun pagedLayout(
    layout: TextLayoutResult,
    content: PagedContent,
    tables: NovelDrawnTables,
    pageHeight: Float,
): PagedLayout =
    PagedLayout(
        text = layout,
        pages =
            NovelPaginator.paginate(
                lines = layout.novelLines(),
                pageHeight = pageHeight,
                images = content.imageSpans(tables = tables),
                tables = content.tableSpans(tables = tables),
            ),
        content = content,
    )

/** The blocks and pages of [layout], kept together so a theme change draws them again without repaginating. */
@Composable
internal fun rememberPagedContent(
    layout: TextLayoutResult,
    blocks: PagedBlocks,
    height: Int,
): PagedLayout {
    val content =
        remember(layout, blocks.annotations, blocks.imageContents, blocks.drawnTables) {
            pagedContent(
                layout = layout,
                annotations = blocks.annotations,
                images = blocks.imageContents,
                tables = blocks.drawnTables,
            )
        }

    return remember(layout, content, height) {
        pagedLayout(
            layout = layout,
            content = content,
            tables = blocks.drawnTables,
            pageHeight = height.toFloat(),
        )
    }
}

/**
 * Draws the illustrations and table grids of [content] that overlap [page], clipped to the page's box. A table is
 * composed and drawn only for the slice of its rows that falls inside the page, so its rows on other pages are
 * neither drawn, hit-tested nor announced here.
 */
@Composable
internal fun PagedOverlays(
    content: PagedContent,
    page: NovelPage,
    appearance: PagedAppearance,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    Box(modifier = modifier.fillMaxSize()) {
        content.blocks.forEach { block ->
            val top = maxOf(a = block.rect.top, b = page.top)
            val bottom = minOf(a = block.rect.bottom, b = page.bottom)

            if (bottom > top) {
                val left = with(density) { block.rect.left.toDp() }
                val offset = with(density) { (top - page.top).toDp() }
                val width = with(density) { block.rect.width.toDp() }
                val height = with(density) { (bottom - top).toDp() }
                val sliceTop = top - block.rect.top
                val sliceBottom = bottom - block.rect.top
                val table = block.table
                val image = block.image
                val isClipped = block.rect.top < page.top || block.rect.bottom > page.bottom

                Box(
                    modifier =
                        Modifier
                            .offset(x = left, y = offset)
                            .size(width = width, height = height)
                            .then(if (isClipped) Modifier.clipToBounds() else Modifier),
                ) {
                    when {
                        table != null -> {
                            TableGrid(
                                drawn = table,
                                color = appearance.color,
                                gestures = appearance.gestures,
                                sliceTop = sliceTop,
                                sliceBottom = sliceBottom,
                            )
                        }

                        image != null -> {
                            image.children("")
                        }
                    }
                }
            }
        }
    }
}
