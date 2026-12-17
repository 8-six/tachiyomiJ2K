package eu.kanade.tachiyomi.feature.reader.manga.state

/** What [planViewerPages] needs to know besides the pages themselves. */
data class PageLayoutOptions(
    val isDouble: Boolean = false,
    val isRightToLeft: Boolean = false,
    val isInverted: Boolean = false,
    val isSplitWide: Boolean = false,
    val isFirstPageAlone: Boolean = true,
)
