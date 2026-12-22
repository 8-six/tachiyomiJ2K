package eu.kanade.tachiyomi.feature.reader.manga.state

/** The viewer item, transitions included, that shows [page]. */
fun MangaReaderUiState.itemOfPage(page: Int): Int = viewerPages.indexOfPage(page) + 1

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
