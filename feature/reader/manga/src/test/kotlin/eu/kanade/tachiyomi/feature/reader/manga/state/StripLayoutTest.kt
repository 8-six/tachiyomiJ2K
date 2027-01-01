package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StripLayoutTest {
    private val strip =
        MangaReaderUiState(
            isLoading = false,
            pages = List(4) { page -> "$page" },
            widePages = setOf(1),
            settings = MangaReaderSettings(defaultReadingMode = ReadingMode.WEBTOON.flagValue, isWebtoonSplit = true),
        )

    @Test
    fun `a split wide page stacks its left half on top unless inverted`() {
        val split = planStripPages(pageCount = 3, widePages = setOf(1), isSplitWide = true, isRightOnTop = false)
        val inverted = planStripPages(pageCount = 3, widePages = setOf(1), isSplitWide = true, isRightOnTop = true)

        assertEquals(
            listOf(
                ViewerPage.Single(0),
                ViewerPage.Half(page = 1, side = PageSide.LEFT),
                ViewerPage.Half(page = 1, side = PageSide.RIGHT),
                ViewerPage.Single(2),
            ),
            split,
        )
        assertEquals(ViewerPage.Half(page = 1, side = PageSide.RIGHT), inverted[1])
    }

    @Test
    fun `without split every page stays whole`() {
        val whole = planStripPages(pageCount = 3, widePages = setOf(1), isSplitWide = false, isRightOnTop = true)

        assertEquals(listOf(0, 1, 2).map { page -> ViewerPage.Single(page) }, whole)
    }

    @Test
    fun `strip items report the page they show`() {
        assertEquals(5, strip.viewerPages.size)
        assertEquals(MangaReaderEvent.PageShown(index = 1, side = PageSide.RIGHT), strip.itemShownEvent(3))
        assertEquals(MangaReaderEvent.PageShown(2), strip.itemShownEvent(4))
        assertEquals(
            MangaReaderEvent.VisiblePagesChanged(first = 1, last = 3),
            strip.visiblePagesEvent(firstItem = 2, lastItem = 5),
        )
        assertEquals(null, strip.visiblePagesEvent(firstItem = 6, lastItem = 6))
        assertEquals(4, strip.itemOfPage(2))
    }

    @Test
    fun `the gapped strip crops with the paged preference and the others with their own`() {
        val settings = MangaReaderSettings(isBorderCropped = true, isWebtoonBorderCropped = false)
        val gapped = strip.copy(settings = settings, viewerFlags = ReadingMode.CONTINUOUS_VERTICAL.flagValue)
        val gapless = strip.copy(settings = settings, viewerFlags = ReadingMode.WEBTOON.flagValue)

        assertTrue(gapped.isStripBorderCropped)
        assertFalse(gapless.isStripBorderCropped)
    }

    @Test
    fun `a cropped half keeps its side of the cropped area`() {
        val bounds = ContentBounds(left = 10, top = 5, right = 90, bottom = 95)

        assertEquals(
            ContentBounds(left = 0, top = 0, right = 100, bottom = 50),
            pageRegion(width = 100, height = 50, bounds = null, side = null),
        )
        assertEquals(
            ContentBounds(left = 10, top = 5, right = 50, bottom = 95),
            pageRegion(width = 100, height = 100, bounds = bounds, side = PageSide.LEFT),
        )
        assertEquals(
            ContentBounds(left = 50, top = 5, right = 90, bottom = 95),
            pageRegion(width = 100, height = 100, bounds = bounds, side = PageSide.RIGHT),
        )
    }
}
