package eu.kanade.tachiyomi.ui.reader.novel

import eu.kanade.tachiyomi.ui.reader.novel.NovelPaginator.MeasuredImage
import eu.kanade.tachiyomi.ui.reader.novel.NovelPaginator.MeasuredRule
import eu.kanade.tachiyomi.ui.reader.novel.NovelPaginator.MeasuredText
import eu.kanade.tachiyomi.ui.reader.novel.NovelPaginator.RuleSlice
import eu.kanade.tachiyomi.ui.reader.novel.NovelPaginator.TextSlice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX: novel support, phase 5
class NovelPaginatorTest {
    /** A text block of [lines] lines of [lineHeight], [chars] characters each, starting at [start]. */
    private fun text(
        start: Int,
        lines: Int,
        lineHeight: Int = 10,
        chars: Int = 5,
        spaceAfter: Int = 0,
    ) = MeasuredText(start, IntArray(lines + 1) { it * lineHeight }, IntArray(lines + 1) { it * chars }, spaceAfter)

    @Test
    fun `blocks fill pages without splitting lines`() {
        val pages = NovelPaginator.paginate(listOf(text(0, 3, spaceAfter = 5), text(16, 4)), pageHeight = 50)
        assertEquals(2, pages.size)
        assertEquals(listOf(TextSlice(0, 0, 3, 0), TextSlice(1, 0, 1, 35)), pages[0].slices)
        assertEquals(listOf(TextSlice(1, 1, 4, 0)), pages[1].slices)
        assertEquals(0, pages[0].startOffset)
        assertEquals(21, pages[1].startOffset)
    }

    @Test
    fun `space after a block is dropped at a page end`() {
        val pages = NovelPaginator.paginate(listOf(text(0, 4, spaceAfter = 20), text(21, 1)), pageHeight = 50)
        assertEquals(2, pages.size)
        assertEquals(listOf(TextSlice(1, 0, 1, 0)), pages[1].slices)
    }

    @Test
    fun `a line taller than the page gets a page`() {
        val pages = NovelPaginator.paginate(listOf(text(0, 2, lineHeight = 80)), pageHeight = 50)
        assertEquals(listOf(listOf(TextSlice(0, 0, 1, 0)), listOf(TextSlice(0, 1, 2, 0))), pages.map { it.slices })
    }

    @Test
    fun `images get their own page and rules are kept`() {
        val pages =
            NovelPaginator.paginate(
                listOf(text(0, 1), MeasuredImage(6), MeasuredRule(8, 10, 0), text(10, 1)),
                pageHeight = 100,
            )
        assertEquals(3, pages.size)
        assertNull(pages[0].image)
        assertEquals(1, pages[1].image)
        assertEquals(6, pages[1].startOffset)
        assertEquals(listOf(RuleSlice(2, 0, 10), TextSlice(3, 0, 1, 10)), pages[2].slices)
        assertEquals(8, pages[2].startOffset)
    }

    @Test
    fun `every line is on exactly one page`() {
        val blocks = (0 until 40).map { text(it * 100, lines = 1 + it % 7, lineHeight = 13 + it % 5, spaceAfter = 9) }
        val pages = NovelPaginator.paginate(blocks, pageHeight = 300)
        blocks.forEachIndexed { index, block ->
            val lines = pages.flatMap { it.slices }.filterIsInstance<TextSlice>().filter { it.blockIndex == index }
            assertEquals((0 until block.lineCount).toList(), lines.flatMap { it.firstLine until it.endLine })
        }
        pages.forEach { page ->
            val bottom =
                page.slices.filterIsInstance<TextSlice>().maxOf {
                    it.y + blocks[it.blockIndex].lineTops[it.endLine] -
                        blocks[it.blockIndex].lineTops[it.firstLine]
                }
            assertTrue("page overflows: $bottom", bottom <= 300)
        }
        assertTrue(pages.zipWithNext().all { (a, b) -> a.startOffset < b.startOffset })
    }

    @Test
    fun `page at an offset`() {
        val pages = NovelPaginator.paginate(listOf(text(0, 10)), pageHeight = 30)
        assertEquals(listOf(0, 15, 30, 45), pages.map { it.startOffset })
        assertEquals(0, NovelPaginator.pageAt(pages, 0))
        assertEquals(0, NovelPaginator.pageAt(pages, 14))
        assertEquals(1, NovelPaginator.pageAt(pages, 15))
        assertEquals(3, NovelPaginator.pageAt(pages, 1000))
        assertEquals(0, NovelPaginator.pageAt(emptyList(), 5))
    }
}
