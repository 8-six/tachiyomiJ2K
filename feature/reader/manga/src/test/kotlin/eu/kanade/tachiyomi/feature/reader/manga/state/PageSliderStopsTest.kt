package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PageSliderStopsTest {
    private val doubleRtl =
        MangaReaderUiState(
            isLoading = false,
            pages = List(6) { page -> "$page" },
            currentPage = 2,
            settings =
                MangaReaderSettings(
                    defaultReadingMode = ReadingMode.RIGHT_TO_LEFT.flagValue,
                    pageLayout = PageLayout.DOUBLE_PAGES,
                ),
        )

    @Test
    fun `a spread is one slider stop labelled with both pages`() {
        val stops = doubleRtl.sliderStops

        // Cover alone, then 2-3, 4-5 and 6 alone.
        assertEquals(listOf(0, 1, 3, 5), stops.map { stop -> stop.page })
        assertEquals(1, stops.indexOfPage(2))
        assertEquals("2-3", doubleRtl.currentPageLabel)
        assertEquals("2-3", doubleRtl.copy(currentPage = 1).currentPageLabel)
        assertEquals("1", doubleRtl.copy(currentPage = 0).currentPageLabel)
    }

    @Test
    fun `both halves of a split page are one stop`() {
        val split =
            doubleRtl.copy(
                widePages = setOf(2),
                settings = doubleRtl.settings.copy(pageLayout = PageLayout.SINGLE_PAGE, isWidePageSplit = true),
            )

        assertEquals(7, split.viewerPages.size)
        assertEquals(listOf(0, 1, 2, 3, 4, 5), split.sliderStops.map { stop -> stop.page })
        assertEquals("3", split.currentPageLabel)
    }

    @Test
    fun `single pages keep one stop per page`() {
        val single = doubleRtl.copy(settings = doubleRtl.settings.copy(pageLayout = PageLayout.SINGLE_PAGE))

        assertEquals(6, single.sliderStops.size)
        assertEquals("3", single.currentPageLabel)
    }
}
