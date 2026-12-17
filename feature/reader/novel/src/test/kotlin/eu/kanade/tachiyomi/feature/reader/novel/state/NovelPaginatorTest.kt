package eu.kanade.tachiyomi.feature.reader.novel.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NovelPaginatorTest {
    private fun lines(vararg blank: Boolean): List<NovelLine> =
        blank.mapIndexed { index, isBlank ->
            NovelLine(
                start = index * 10,
                end = index * 10 + 10,
                top = index * 20f,
                bottom = index * 20f + 20f,
                isBlank = isBlank,
            )
        }

    @Test
    fun `pages hold whole lines`() {
        val pages = NovelPaginator.paginate(lines(false, false, false, false, false), pageHeight = 45f)

        assertEquals(
            listOf(
                NovelPage(start = 0, end = 20, top = 0f, bottom = 40f),
                NovelPage(start = 20, end = 40, top = 40f, bottom = 80f),
                NovelPage(start = 40, end = 50, top = 80f, bottom = 100f),
            ),
            pages,
        )
    }

    @Test
    fun `blank lines at the top of a page are skipped but keep their characters`() {
        val pages = NovelPaginator.paginate(lines(false, false, true, false), pageHeight = 40f)

        assertEquals(NovelPage(start = 20, end = 40, top = 60f, bottom = 80f), pages[1])
        assertEquals(2, pages.size)
    }

    @Test
    fun `a line taller than the page gets a page of its own`() {
        val tall = listOf(NovelLine(start = 0, end = 5, top = 0f, bottom = 100f, isBlank = false))

        assertEquals(listOf(NovelPage(start = 0, end = 5, top = 0f, bottom = 100f)), NovelPaginator.paginate(tall, 40f))
        assertEquals(emptyList<NovelPage>(), NovelPaginator.paginate(emptyList(), pageHeight = 40f))
    }

    @Test
    fun `an offset maps to the page that shows it`() {
        val pages = NovelPaginator.paginate(lines(false, false, false, false, false), pageHeight = 45f)

        assertEquals(0, NovelPaginator.pageOf(pages, offset = 0L))
        assertEquals(0, NovelPaginator.pageOf(pages, offset = 19L))
        assertEquals(1, NovelPaginator.pageOf(pages, offset = 20L))
        assertEquals(2, NovelPaginator.pageOf(pages, offset = 500L))
        assertEquals(0, NovelPaginator.pageOf(emptyList(), offset = 5L))
    }
}
