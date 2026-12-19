package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PageLayoutPlannerTest {
    private val double = PageLayoutOptions(isDouble = true)

    @Test
    fun `single pages show one page per item and keep wide pages whole without split`() {
        val items = planViewerPages(pageCount = 3, widePages = setOf(1), options = PageLayoutOptions())

        assertEquals(listOf(0, 1, 2).map { page -> ViewerPage.Single(page) }, items)
    }

    @Test
    fun `a split wide page shows its reading side first`() {
        val ltr = planViewerPages(pageCount = 2, widePages = setOf(1), options = PageLayoutOptions(isSplitWide = true))
        val rtl =
            planViewerPages(
                pageCount = 2,
                widePages = setOf(1),
                options = PageLayoutOptions(isSplitWide = true, isRightToLeft = true),
            )
        val invertedRtl =
            planViewerPages(
                pageCount = 2,
                widePages = setOf(1),
                options = PageLayoutOptions(isSplitWide = true, isRightToLeft = true, isInverted = true),
            )

        assertEquals(
            listOf(ViewerPage.Single(0), ViewerPage.Half(1, PageSide.LEFT), ViewerPage.Half(1, PageSide.RIGHT)),
            ltr,
        )
        assertEquals(PageSide.RIGHT, (rtl[1] as ViewerPage.Half).side)
        assertEquals(PageSide.LEFT, (invertedRtl[1] as ViewerPage.Half).side)
    }

    @Test
    fun `double pages keep the cover alone and pair the rest in reading order`() {
        val items = planViewerPages(pageCount = 5, widePages = emptySet(), options = double)

        assertEquals(
            listOf(
                ViewerPage.Single(0),
                ViewerPage.Double(left = 1, right = 2, page = 1),
                ViewerPage.Double(left = 3, right = 4, page = 3),
            ),
            items,
        )
    }

    @Test
    fun `a wide page stands alone and isolates the page that would pair with it`() {
        val items = planViewerPages(pageCount = 6, widePages = setOf(2), options = double)

        assertEquals(
            listOf(
                ViewerPage.Single(0),
                ViewerPage.Single(1),
                ViewerPage.Single(2),
                ViewerPage.Double(left = 3, right = 4, page = 3),
                ViewerPage.Single(5),
            ),
            items,
        )
    }

    @Test
    fun `right to left spreads put the first page on the right and inverting flips them`() {
        val rtl = planViewerPages(pageCount = 3, widePages = emptySet(), options = double.copy(isRightToLeft = true))
        val inverted =
            planViewerPages(
                pageCount = 3,
                widePages = emptySet(),
                options = double.copy(isInverted = true, isFirstPageAlone = false),
            )

        assertEquals(ViewerPage.Double(left = 2, right = 1, page = 1), rtl[1])
        assertEquals(ViewerPage.Double(left = 1, right = 0, page = 0), inverted.first())
        assertEquals(ViewerPage.Single(2), inverted.last())
    }

    @Test
    fun `a page finds its item, the second page of a spread included`() {
        val items = planViewerPages(pageCount = 5, widePages = emptySet(), options = double)

        assertEquals(0, items.indexOfPage(0))
        assertEquals(1, items.indexOfPage(2))
        assertEquals(2, items.indexOfPage(4))
        assertEquals(2, items.indexOfPage(9))
    }

    @Test
    fun `automatic layout doubles only in landscape and zoom start follows the reading side`() {
        assertTrue(PageLayout.AUTOMATIC.isDouble(isLandscape = true))
        assertFalse(PageLayout.AUTOMATIC.isDouble(isLandscape = false))
        assertTrue(PageLayout.DOUBLE_PAGES.isDouble(isLandscape = false))
        assertEquals(PageLayout.AUTOMATIC, PageLayout.fromPreference(9))
        assertEquals(1, ZoomStart.AUTOMATIC.bias(isRightToLeft = true))
        assertEquals(-1, ZoomStart.AUTOMATIC.bias(isRightToLeft = false))
        assertEquals(0, ZoomStart.fromPreference(4).bias(isRightToLeft = true))
    }
}
