package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.Immutable

/** The page a long press picked and, when the reader shows a spread, its other page. */
@Immutable
data class LongPressedPages(
    val page: Int,
    val second: Int? = null,
    /** Whether [page] is drawn left of [second], so a combined image keeps the reader's layout. */
    val isPageOnLeft: Boolean = true,
) {
    /** J2K's order: the second page's actions, the first page's, then the spread as one image. */
    val actions: List<PageAction>
        get() =
            if (second == null) {
                listOf(PageAction.SHARE, PageAction.SAVE, PageAction.SET_COVER)
            } else {
                listOf(
                    PageAction.SHARE_SECOND,
                    PageAction.SAVE_SECOND,
                    PageAction.SET_SECOND_AS_COVER,
                    PageAction.SHARE_FIRST,
                    PageAction.SAVE_FIRST,
                    PageAction.SET_FIRST_AS_COVER,
                    PageAction.SHARE_COMBINED,
                    PageAction.SAVE_COMBINED,
                )
            }

    companion object {
        /** The pages of a viewer item: a spread's two pages as the reader draws them, else the one page. */
        fun from(item: ViewerPage): LongPressedPages =
            when (item) {
                is ViewerPage.Double -> {
                    LongPressedPages(page = item.page, second = item.second, isPageOnLeft = item.page == item.left)
                }

                is ViewerPage.Single, is ViewerPage.Half -> {
                    LongPressedPages(page = item.page)
                }
            }
    }
}

/** The page indices [target] works on, in reading order. */
internal fun LongPressedPages.pagesOf(target: PageTarget): List<Int> =
    when (target) {
        PageTarget.SINGLE, PageTarget.FIRST -> listOf(page)
        PageTarget.SECOND -> listOfNotNull(second)
        PageTarget.COMBINED -> listOfNotNull(page, second)
    }
