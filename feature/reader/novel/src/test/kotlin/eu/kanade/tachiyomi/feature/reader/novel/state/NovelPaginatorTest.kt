package eu.kanade.tachiyomi.feature.reader.novel.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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
    fun `a last page with one line takes another from the page before it`() {
        val pages = NovelPaginator.paginate(lines(false, false, false, false), pageHeight = 60f)

        assertEquals(
            listOf(
                NovelPage(start = 0, end = 20, top = 0f, bottom = 40f),
                NovelPage(start = 20, end = 40, top = 40f, bottom = 80f),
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
    fun `an image that fits stays on the current page and one without room moves on`() {
        val lines =
            listOf(
                NovelLine(start = 0, end = 10, top = 0f, bottom = 20f, isBlank = false),
                NovelLine(start = 10, end = 11, top = 20f, bottom = 90f, isBlank = false),
                NovelLine(start = 11, end = 20, top = 90f, bottom = 110f, isBlank = false),
            )
        val image = NovelPaginator.ImageSpan(start = 10, end = 11, top = 20f, bottom = 90f)
        val pages = NovelPaginator.paginate(lines = lines, pageHeight = 100f, images = listOf(image))

        assertEquals(
            listOf(
                NovelPage(start = 0, end = 11, top = 0f, bottom = 90f),
                NovelPage(start = 11, end = 20, top = 90f, bottom = 110f),
            ),
            pages,
        )
        assertEquals(
            listOf(
                NovelPage(start = 0, end = 10, top = 0f, bottom = 80f),
                NovelPage(start = 10, end = 11, top = 80f, bottom = 120f),
            ),
            NovelPaginator.paginate(
                lines =
                    listOf(
                        NovelLine(start = 0, end = 10, top = 0f, bottom = 80f, isBlank = false),
                        NovelLine(start = 10, end = 11, top = 80f, bottom = 120f, isBlank = false),
                    ),
                pageHeight = 100f,
                images = listOf(NovelPaginator.ImageSpan(start = 10, end = 11, top = 80f, bottom = 120f)),
            ),
        )
    }

    @Test
    fun `an image taller than the page is fitted to a page of its own`() {
        val pages =
            NovelPaginator.paginate(
                lines = listOf(NovelLine(start = 10, end = 11, top = 20f, bottom = 260f, isBlank = false)),
                pageHeight = 100f,
                images = listOf(NovelPaginator.ImageSpan(start = 10, end = 11, top = 20f, bottom = 260f)),
            )

        assertEquals(1, pages.size)
        assertEquals(NovelPage(start = 10, end = 11, top = 20f, bottom = 120f), pages[0])
    }

    @Test
    fun `a fitting table stays together on the current page or moves on whole`() {
        val rows =
            listOf(
                NovelPaginator.TableRowSpan(start = 10, end = 20, top = 20f, bottom = 40f),
                NovelPaginator.TableRowSpan(start = 20, end = 30, top = 40f, bottom = 60f),
            )
        val lines =
            listOf(
                NovelLine(start = 0, end = 10, top = 0f, bottom = 20f, isBlank = false),
                NovelLine(start = 10, end = 30, top = 20f, bottom = 60f, isBlank = false),
                NovelLine(start = 30, end = 40, top = 60f, bottom = 80f, isBlank = false),
            )
        val pages =
            NovelPaginator.paginate(
                lines = lines,
                pageHeight = 100f,
                tables = listOf(NovelPaginator.TableSpan(rows = rows)),
            )

        assertEquals(listOf(NovelPage(start = 0, end = 40, top = 0f, bottom = 80f)), pages)
        assertEquals(
            listOf(
                NovelPage(start = 0, end = 10, top = 0f, bottom = 80f),
                NovelPage(start = 10, end = 30, top = 80f, bottom = 140f),
            ),
            NovelPaginator.paginate(
                lines =
                    listOf(
                        NovelLine(start = 0, end = 10, top = 0f, bottom = 80f, isBlank = false),
                        NovelLine(start = 10, end = 30, top = 80f, bottom = 140f, isBlank = false),
                    ),
                pageHeight = 100f,
                tables =
                    listOf(
                        NovelPaginator.TableSpan(
                            rows =
                                listOf(
                                    NovelPaginator.TableRowSpan(start = 10, end = 20, top = 80f, bottom = 110f),
                                    NovelPaginator.TableRowSpan(start = 20, end = 30, top = 110f, bottom = 140f),
                                ),
                        ),
                    ),
            ),
        )
    }

    @Test
    fun `a table taller than the page is split between rows`() {
        val rows =
            listOf(
                NovelPaginator.TableRowSpan(start = 0, end = 10, top = 0f, bottom = 40f),
                NovelPaginator.TableRowSpan(start = 10, end = 20, top = 40f, bottom = 80f),
                NovelPaginator.TableRowSpan(start = 20, end = 30, top = 80f, bottom = 120f),
            )
        val pages =
            NovelPaginator.paginate(
                lines = listOf(NovelLine(start = 0, end = 30, top = 0f, bottom = 120f, isBlank = false)),
                pageHeight = 100f,
                tables = listOf(NovelPaginator.TableSpan(rows = rows)),
            )

        assertEquals(NovelPage(start = 0, end = 20, top = 0f, bottom = 80f), pages[0])
        assertEquals(NovelPage(start = 20, end = 30, top = 80f, bottom = 120f), pages[1])
    }

    @Test
    fun `a table row taller than the page is split at its cell line boundaries`() {
        val row =
            NovelPaginator.TableRowSpan(
                start = 0,
                end = 30,
                top = 0f,
                bottom = 160f,
                cuts = listOf(60f, 120f),
            )
        val pages =
            NovelPaginator.paginate(
                lines = listOf(NovelLine(start = 0, end = 30, top = 0f, bottom = 160f, isBlank = false)),
                pageHeight = 80f,
                tables = listOf(NovelPaginator.TableSpan(rows = listOf(row))),
            )

        assertEquals(
            listOf(
                NovelPage(start = 0, end = 30, top = 0f, bottom = 60f),
                NovelPage(start = 0, end = 30, top = 60f, bottom = 120f),
                NovelPage(start = 0, end = 30, top = 120f, bottom = 160f),
            ),
            pages,
        )
        assertTrue(pages.all { page -> page.bottom - page.top <= 80f })
    }

    @Test
    fun `a table row taller than the page without line cuts is split to fit`() {
        val row = NovelPaginator.TableRowSpan(start = 0, end = 30, top = 0f, bottom = 250f)
        val pages =
            NovelPaginator.paginate(
                lines = listOf(NovelLine(start = 0, end = 30, top = 0f, bottom = 250f, isBlank = false)),
                pageHeight = 100f,
                tables = listOf(NovelPaginator.TableSpan(rows = listOf(row))),
            )

        assertEquals(
            listOf(
                NovelPage(start = 0, end = 30, top = 0f, bottom = 100f),
                NovelPage(start = 0, end = 30, top = 100f, bottom = 200f),
                NovelPage(start = 0, end = 30, top = 200f, bottom = 250f),
            ),
            pages,
        )
    }

    @Test
    fun `an empty chapter has no pages`() {
        assertEquals(emptyList<NovelPage>(), NovelPaginator.paginate(lines = emptyList(), pageHeight = 100f))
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
