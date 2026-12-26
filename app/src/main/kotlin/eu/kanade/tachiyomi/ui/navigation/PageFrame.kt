package eu.kanade.tachiyomi.ui.navigation

/** How one page is drawn at one moment; only layer properties, so nothing is laid out again. */
internal data class PageFrame(
    val alpha: Float = 1f,
    val translationDp: Float = 0f,
    /** The way it moved in widths of the page, added to [translationDp]. */
    val translationWidths: Float = 0f,
    val scale: Float = 1f,
    /** How dark the shadow at its left edge is. */
    val shadow: Float = 0f,
)
