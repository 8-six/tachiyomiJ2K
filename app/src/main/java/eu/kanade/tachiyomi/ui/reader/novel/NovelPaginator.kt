package eu.kanade.tachiyomi.ui.reader.novel

// 8SIX -->

/**
 * Cuts a chapter into pages by line, without Android types so it can be tested on the JVM. A page never splits a
 * line; a paragraph taller than what is left continues on the next page; an image gets a page of its own; the space
 * after a block is dropped at the top of a page.
 */
object NovelPaginator {
    /** A block measured at the reader's width. */
    sealed interface Measured {
        /** First character of the block in the chapter text. */
        val start: Int
        val spaceAfter: Int
    }

    /**
     * A text block: [lineTops] has one entry per line plus the bottom of the last line; [lineStarts] has the first
     * character of each line in the block, plus the block's length.
     */
    class MeasuredText(
        override val start: Int,
        val lineTops: IntArray,
        val lineStarts: IntArray,
        override val spaceAfter: Int,
    ) : Measured {
        val lineCount get() = lineTops.size - 1
    }

    class MeasuredRule(
        override val start: Int,
        val height: Int,
        override val spaceAfter: Int,
    ) : Measured

    class MeasuredImage(
        override val start: Int,
    ) : Measured {
        override val spaceAfter = 0
    }

    sealed interface Slice {
        val blockIndex: Int

        /** Top of the slice in the page. */
        val y: Int
    }

    /** Lines [firstLine] until [endLine] of a text block. */
    data class TextSlice(
        override val blockIndex: Int,
        val firstLine: Int,
        val endLine: Int,
        override val y: Int,
    ) : Slice

    data class RuleSlice(
        override val blockIndex: Int,
        override val y: Int,
        val height: Int,
    ) : Slice

    data class Page(
        val slices: List<Slice>,
        /** First character on the page, in the chapter text. */
        val startOffset: Int,
        /** The block index of the image filling the page, or null for a text page. */
        val image: Int? = null,
    )

    fun paginate(
        blocks: List<Measured>,
        pageHeight: Int,
    ): List<Page> {
        val height = pageHeight.coerceAtLeast(1)
        val pages = mutableListOf<Page>()
        var slices = mutableListOf<Slice>()
        var startOffset = -1
        var y = 0

        fun endPage() {
            if (slices.isNotEmpty()) pages += Page(slices, startOffset)
            slices = mutableListOf()
            startOffset = -1
            y = 0
        }

        blocks.forEachIndexed { index, block ->
            when (block) {
                is MeasuredImage -> {
                    endPage()
                    pages += Page(emptyList(), block.start, image = index)
                }
                is MeasuredRule -> {
                    if (y > 0 && y + block.height > height) endPage()
                    if (startOffset < 0) startOffset = block.start
                    slices += RuleSlice(index, y, block.height)
                    y += block.height
                }
                is MeasuredText -> {
                    var line = 0
                    while (line < block.lineCount) {
                        val top = block.lineTops[line]
                        var end = line
                        // As many lines as fit; at least one, so a line taller than the page still shows
                        while (end < block.lineCount && (end == line && y == 0 || y + block.lineTops[end + 1] - top <= height)) end++
                        if (end == line) {
                            endPage()
                            continue
                        }
                        if (startOffset < 0) startOffset = block.start + block.lineStarts[line]
                        slices += TextSlice(index, line, end, y)
                        y += block.lineTops[end] - top
                        line = end
                        if (line < block.lineCount) endPage()
                    }
                }
            }
            if (block !is MeasuredImage && slices.isNotEmpty()) {
                if (y + block.spaceAfter >= height) endPage() else y += block.spaceAfter
            }
        }
        endPage()
        return pages
    }

    /** The index of the page showing [offset]. */
    fun pageAt(
        pages: List<Page>,
        offset: Int,
    ): Int {
        if (pages.isEmpty()) return 0
        var low = 0
        var high = pages.lastIndex
        while (low < high) {
            val mid = (low + high + 1) / 2
            if (pages[mid].startOffset <= offset) low = mid else high = mid - 1
        }
        return low
    }
}
// 8SIX <--
