package eu.kanade.tachiyomi.feature.reader.manga.state

/** The viewer item, transitions included, that shows [page], on its [side] half when that page is split. */
fun MangaReaderUiState.itemOfPage(
    page: Int,
    side: PageSide? = null,
): Int {
    val half = viewerPages.indexOfFirst { item -> side != null && item.page == page && item.side == side }

    return (if (half >= 0) half else viewerPages.indexOfPage(page)) + 1
}

/**
 * A key for the viewer item at [item], transitions included, so a viewer stays on the same page when a page before it
 * is decoded wide and splits into two items.
 */
internal fun List<ViewerPage>.itemKey(item: Int): String =
    when (val page = getOrNull(item - 1)) {
        null -> if (item == 0) "previous" else "next"
        is ViewerPage.Half -> "${page.page}-${page.side}"
        is ViewerPage.Single, is ViewerPage.Double -> page.page.toString()
    }

internal fun MangaReaderUiState.layoutOptions(): PageLayoutOptions =
    PageLayoutOptions(
        isDouble = settings.pageLayout.isDouble(isLandscape),
        // J2K's shift moves the pairs one page over, by leaving the cover alone or pairing it.
        isFirstPageAlone = !isDoublePageShifted,
        isRightToLeft = readingMode == ReadingMode.RIGHT_TO_LEFT,
        isInverted = settings.isDoublePageInverted,
        isSplitWide = settings.isWidePageSplit || settings.pageLayout == PageLayout.SPLIT_PAGES,
    )

/** Pages a decode found wider than tall; they stay wide after their bitmaps are released. */
internal fun MangaReaderEvent.PageImagesChanged.wideKeys(): Set<Int> =
    images.filterValues { image -> image.width > image.height }.keys
