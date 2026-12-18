package eu.kanade.tachiyomi.feature.reader.novel.state

/**
 * Splits a laid out chapter into pages of whole lines, images and table rows. Text lines taller than a page get a
 * page of their own, and blank lines at the top of a page belong to it without being drawn, so no page opens with an
 * empty gap. An image or table that fits a page stays on the current page when it has room, else moves to the next;
 * an image taller than a page is fitted to it and a taller table is cut between its rows, or inside an over-height
 * row at its cells' text line boundaries.
 */
object NovelPaginator {
    /** An image in the chapter layout: its character range and the placeholder's vertical band. */
    data class ImageSpan(
        val start: Int,
        val end: Int,
        val top: Float,
        val bottom: Float,
    )

    /** One row of a table in the chapter layout: its character range, its vertical band and its line boundaries. */
    data class TableRowSpan(
        val start: Int,
        val end: Int,
        val top: Float,
        val bottom: Float,
        val cuts: List<Float> = emptyList(),
    )

    /** A table in the chapter layout, by its rows in order. */
    data class TableSpan(
        val rows: List<TableRowSpan>,
    )

    fun paginate(
        lines: List<NovelLine>,
        pageHeight: Float,
        images: List<ImageSpan> = emptyList(),
        tables: List<TableSpan> = emptyList(),
    ): List<NovelPage> {
        val segments = segmentsOf(lines = lines, images = images, tables = tables, pageHeight = pageHeight)

        return pagesOf(segments = segments, pageHeight = pageHeight)
    }

    /** The page that shows [offset], or the first page. A row split across pages maps to its first part. */
    fun pageOf(
        pages: List<NovelPage>,
        offset: Long,
    ): Int =
        pages
            .indexOfFirst { page -> offset < page.end }
            .takeIf { index -> index >= 0 }
            ?: pages.lastIndex.coerceAtLeast(0)

    private fun segmentsOf(
        lines: List<NovelLine>,
        images: List<ImageSpan>,
        tables: List<TableSpan>,
        pageHeight: Float,
    ): List<Segment> {
        val segments = mutableListOf<Segment>()

        for (line in lines) {
            val table = tables.firstOrNull { table -> table.rows.any { row -> row.start in line.start until line.end } }
            val image = images.firstOrNull { image -> image.start in line.start until line.end }

            when {
                table != null -> segments += tableSegments(table = table, pageHeight = pageHeight)
                image != null -> segments += imageSegment(image = image, pageHeight = pageHeight)
                else -> segments += TextSegment(line)
            }
        }

        return segments
    }

    private fun tableSegments(
        table: TableSpan,
        pageHeight: Float,
    ): List<Segment> {
        val first = table.rows.firstOrNull() ?: return emptyList()
        val last = table.rows.last()

        return if (last.bottom - first.top <= pageHeight) {
            listOf(BlockSegment(start = first.start, end = last.end, top = first.top, bottom = last.bottom))
        } else {
            table.rows.flatMap { row -> rowSegments(row = row, pageHeight = pageHeight) }
        }
    }

    private fun rowSegments(
        row: TableRowSpan,
        pageHeight: Float,
    ): List<Segment> {
        val height = pageHeight.coerceAtLeast(1f)

        if (row.bottom - row.top <= height) {
            return listOf(BlockSegment(start = row.start, end = row.end, top = row.top, bottom = row.bottom))
        }

        val segments = mutableListOf<Segment>()
        var top = row.top

        while (top < row.bottom) {
            val limit = top + height
            val cut =
                if (row.bottom <= limit) {
                    row.bottom
                } else {
                    row.cuts.filter { cut -> cut > top && cut <= limit }.maxOrNull() ?: minOf(a = limit, b = row.bottom)
                }

            segments += BlockSegment(start = row.start, end = row.end, top = top, bottom = cut)
            top = cut
        }

        return segments
    }

    private fun imageSegment(
        image: ImageSpan,
        pageHeight: Float,
    ): Segment {
        val height = (image.bottom - image.top).coerceIn(minimumValue = 1f, maximumValue = pageHeight.coerceAtLeast(1f))

        return BlockSegment(start = image.start, end = image.end, top = image.top, bottom = image.top + height)
    }

    private fun pagesOf(
        segments: List<Segment>,
        pageHeight: Float,
    ): List<NovelPage> {
        val pages = mutableListOf<NovelPage>()
        var index = 0

        while (index < segments.size) {
            val first = firstShown(segments = segments, index = index)
            val top = segments[first].top
            val last = lastShown(segments = segments, first = first, top = top, pageHeight = pageHeight)

            pages +=
                NovelPage(
                    start = segments[index].start,
                    end = segments[last].end,
                    top = top,
                    bottom = segments[last].bottom,
                )
            index = last + 1
        }

        return pages
    }

    private fun firstShown(
        segments: List<Segment>,
        index: Int,
    ): Int {
        var first = index

        while (first < segments.lastIndex && segments[first].isBlank) first++

        return first
    }

    private fun lastShown(
        segments: List<Segment>,
        first: Int,
        top: Float,
        pageHeight: Float,
    ): Int {
        var last = first

        while (last < segments.lastIndex && segments[last + 1].bottom - top <= pageHeight) last++

        return last
    }

    private sealed interface Segment {
        val start: Int
        val end: Int
        val top: Float
        val bottom: Float
        val isBlank: Boolean
    }

    private data class TextSegment(
        override val start: Int,
        override val end: Int,
        override val top: Float,
        override val bottom: Float,
        override val isBlank: Boolean,
    ) : Segment {
        constructor(line: NovelLine) : this(
            start = line.start,
            end = line.end,
            top = line.top,
            bottom = line.bottom,
            isBlank = line.isBlank,
        )
    }

    private data class BlockSegment(
        override val start: Int,
        override val end: Int,
        override val top: Float,
        override val bottom: Float,
    ) : Segment {
        override val isBlank: Boolean get() = false
    }
}
