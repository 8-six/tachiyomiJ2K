package eu.kanade.tachiyomi.feature.reader.novel.state

/**
 * Splits a laid out chapter into pages of whole lines. A line taller than the page gets a page of its own, and blank
 * lines at the top of a page belong to it without being drawn, so no page opens with an empty gap.
 */
object NovelPaginator {
    fun paginate(
        lines: List<NovelLine>,
        pageHeight: Float,
    ): List<NovelPage> {
        val pages = mutableListOf<NovelPage>()
        var index = 0

        while (index < lines.size) {
            val start = lines[index].start
            var first = index

            while (first < lines.lastIndex && lines[first].isBlank) first++

            val top = lines[first].top
            var last = first

            while (last < lines.lastIndex && lines[last + 1].bottom - top <= pageHeight) last++

            pages += NovelPage(start = start, end = lines[last].end, top = top, bottom = lines[last].bottom)
            index = last + 1
        }

        return pages
    }

    /** The page that shows [offset], or the first page. */
    fun pageOf(
        pages: List<NovelPage>,
        offset: Long,
    ): Int = pages.indexOfLast { page -> page.start <= offset }.coerceAtLeast(0)
}
