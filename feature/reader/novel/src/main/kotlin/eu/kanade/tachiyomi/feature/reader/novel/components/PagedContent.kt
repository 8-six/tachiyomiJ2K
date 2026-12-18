package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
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
        val content: InlineTextContent,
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
    }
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
    inlineContent: Map<String, InlineTextContent>,
): PagedContent {
    val rects = layout.placeholderRects
    val blocks = mutableListOf<PagedContent.PagedBlock>()

    annotations.forEachIndexed { index, (id, range) ->
        val rect = rects.getOrNull(index)
        val content = inlineContent[id]

        if (rect != null && content != null) {
            blocks += PagedContent.PagedBlock(id = id, offset = range.start, rect = rect, content = content)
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

                    NovelPaginator.TableRowSpan(
                        start = table.start + rowStart,
                        end = table.start + rowEnd,
                        top = block.rect.top + tops[index],
                        bottom = block.rect.top + tops[index + 1],
                    )
                }

            spans += NovelPaginator.TableSpan(rows = rows)
        }
    }

    return spans
}

/** The pages of [layout] with its illustrations and tables split across them. */
internal fun pagedLayout(
    layout: TextLayoutResult,
    content: PagedContent,
    tables: NovelDrawnTables,
    pageHeight: Float,
    color: Color,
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
        color = color,
        content = content,
    )

/** Draws the illustrations and table grids of [content] that overlap [page], clipped to the page's box. */
@Composable
internal fun PagedOverlays(
    content: PagedContent,
    page: NovelPage,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    Box(modifier = modifier.fillMaxSize()) {
        content.blocks.forEach { block ->
            if (block.rect.bottom > page.top && block.rect.top < page.bottom) {
                val left = with(density) { block.rect.left.toDp() }
                val top = with(density) { (block.rect.top - page.top).toDp() }
                val width = with(density) { block.rect.width.toDp() }
                val height = with(density) { block.rect.height.toDp() }

                Box(modifier = Modifier.offset(x = left, y = top).size(width = width, height = height)) {
                    block.content.children("")
                }
            }
        }
    }
}
