package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.unit.LayoutDirection

/**
 * The page slider's stops: J2K's seekbar moves over a spread in one step, and both halves of a split page are the
 * same page, so each stop is the first item that shows a new page.
 */
val MangaReaderUiState.sliderStops: List<ViewerPage>
    get() = viewerPages.distinctBy { item -> item.page }

/**
 * J2K's seekbar runs right to left only in the right to left pager, so dragging it follows the pages; its chapter
 * buttons and page numbers swap sides with it. Every other mode runs left to right, whatever the app's language.
 */
val MangaReaderUiState.sliderLayoutDirection: LayoutDirection
    get() = if (readingMode == ReadingMode.RIGHT_TO_LEFT) LayoutDirection.Rtl else LayoutDirection.Ltr

/** The number the chrome shows for the current page: both pages of a spread, as J2K writes "3-4". */
val MangaReaderUiState.currentPageLabel: String
    get() =
        viewerPages
            .getOrNull(itemOfPage(currentPage) - 1)
            ?.takeIf { item -> item.page == currentPage || (item as? ViewerPage.Double)?.second == currentPage }
            ?.label()
            ?: (currentPage + 1).toString()

/** One based page numbers in the order the spread is drawn, as J2K writes "4-3" for a right to left spread. */
fun ViewerPage.label(): String =
    when (this) {
        is ViewerPage.Double -> "${left + 1}-${right + 1}"
        is ViewerPage.Single, is ViewerPage.Half -> (page + 1).toString()
    }
