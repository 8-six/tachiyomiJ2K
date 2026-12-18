package eu.kanade.tachiyomi.feature.reader.manga.state

/**
 * J2K's pager layout over [pageCount] pages, [widePages] being the decoded pages wider than tall.
 *
 * Double pages: a wide page always stands alone, and so does the cover when [PageLayoutOptions.isFirstPageAlone];
 * a page that would have to pair with a wide page stands alone instead, as J2K isolates it. Single pages: a wide
 * page splits in two halves when asked, the half read first coming first.
 */
fun planViewerPages(
    pageCount: Int,
    widePages: Set<Int>,
    options: PageLayoutOptions,
): List<ViewerPage> =
    if (options.isDouble) {
        pairPages(pageCount = pageCount, widePages = widePages, options = options)
    } else {
        (0 until pageCount).flatMap { page ->
            if (options.isSplitWide && page in widePages) {
                splitPage(page = page, options = options)
            } else {
                listOf(
                    ViewerPage.Single(page),
                )
            }
        }
    }

/**
 * J2K's long strip over [pageCount] pages: with [isSplitWide], a wide page becomes its two halves stacked one above the
 * other, the left half on top unless [isRightOnTop], as J2K's webtoon split ignores the reading direction.
 */
fun planStripPages(
    pageCount: Int,
    widePages: Set<Int>,
    isSplitWide: Boolean,
    isRightOnTop: Boolean,
): List<ViewerPage> =
    (0 until pageCount).flatMap { page ->
        if (isSplitWide && page in widePages) {
            val top = if (isRightOnTop) PageSide.RIGHT else PageSide.LEFT
            val bottom = if (isRightOnTop) PageSide.LEFT else PageSide.RIGHT

            listOf(ViewerPage.Half(page = page, side = top), ViewerPage.Half(page = page, side = bottom))
        } else {
            listOf(ViewerPage.Single(page))
        }
    }

/** The index of the item that shows [page], or the nearest earlier one while the layout settles. */
fun List<ViewerPage>.indexOfPage(page: Int): Int {
    val exact = indexOfFirst { item -> item.page == page || (item as? ViewerPage.Double)?.second == page }

    return if (exact >= 0) exact else indexOfLast { item -> item.page <= page }.coerceAtLeast(0)
}

private fun splitPage(
    page: Int,
    options: PageLayoutOptions,
): List<ViewerPage> {
    // J2K reads the right half first in right to left, and inverting double pages flips that too.
    val first = if (options.isRightToLeft != options.isInverted) PageSide.RIGHT else PageSide.LEFT
    val second = if (first == PageSide.LEFT) PageSide.RIGHT else PageSide.LEFT

    return listOf(ViewerPage.Half(page = page, side = first), ViewerPage.Half(page = page, side = second))
}

private fun pairPages(
    pageCount: Int,
    widePages: Set<Int>,
    options: PageLayoutOptions,
): List<ViewerPage> {
    val items = mutableListOf<ViewerPage>()
    var page = 0

    while (page < pageCount) {
        val next = page + 1
        val isCoverAlone = page == 0 && options.isFirstPageAlone
        val isAlone = page in widePages || isCoverAlone
        val isPairable = !isAlone && next < pageCount && next !in widePages

        if (isPairable) {
            items += spread(first = page, second = next, options = options)
            page += 2
        } else {
            items += ViewerPage.Single(page)
            page += 1
        }
    }

    return items
}

private fun spread(
    first: Int,
    second: Int,
    options: PageLayoutOptions,
): ViewerPage.Double {
    val isFirstOnRight = options.isRightToLeft != options.isInverted

    return ViewerPage.Double(
        left = if (isFirstOnRight) second else first,
        right = if (isFirstOnRight) first else second,
        page = first,
    )
}
