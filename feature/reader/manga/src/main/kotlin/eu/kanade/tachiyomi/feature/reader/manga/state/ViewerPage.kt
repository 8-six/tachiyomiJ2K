package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.Immutable

/** One item of the paged viewer: a page, two pages side by side, or one half of a wide page. */
@Immutable
sealed interface ViewerPage {
    /** The page whose number the chrome shows and the history saves for this item. */
    val page: Int

    /** The half of a wide page this item shows, or null when it shows whole pages. */
    val side: PageSide?
        get() = null

    data class Single(
        override val page: Int,
    ) : ViewerPage

    /** [page] is read first; [left] and [right] are where the two pages are drawn. */
    data class Double(
        val left: Int,
        val right: Int,
        override val page: Int,
    ) : ViewerPage {
        val second: Int
            get() = if (page == left) right else left
    }

    data class Half(
        override val page: Int,
        override val side: PageSide,
    ) : ViewerPage
}
