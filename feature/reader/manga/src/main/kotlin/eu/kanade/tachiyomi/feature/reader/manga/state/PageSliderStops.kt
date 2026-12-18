package eu.kanade.tachiyomi.feature.reader.manga.state

/**
 * The page slider's stops: J2K's seekbar moves over a spread in one step, and both halves of a split page are the
 * same page, so each stop is the first item that shows a new page.
 */
val MangaReaderUiState.sliderStops: List<ViewerPage>
    get() = viewerPages.distinctBy { item -> item.page }

/** The number the chrome shows for the current page: both pages of a spread, as J2K writes "3-4". */
val MangaReaderUiState.currentPageLabel: String
    get() =
        viewerPages
            .getOrNull(itemOfPage(currentPage) - 1)
            ?.takeIf { item -> item.page == currentPage || (item as? ViewerPage.Double)?.second == currentPage }
            ?.label()
            ?: (currentPage + 1).toString()

/** One based page numbers, the lower first, as J2K labels a spread whatever side it is read from. */
fun ViewerPage.label(): String =
    when (this) {
        is ViewerPage.Double -> "${minOf(a = left, b = right) + 1}-${maxOf(a = left, b = right) + 1}"
        is ViewerPage.Single, is ViewerPage.Half -> (page + 1).toString()
    }
