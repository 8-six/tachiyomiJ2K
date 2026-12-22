package eu.kanade.tachiyomi.ui.navigation

/** How one page is drawn at one moment; only layer properties, so nothing is laid out again. */
internal data class PageFrame(
    val alpha: Float = 1f,
    val translationDp: Float = 0f,
    val scale: Float = 1f,
    val cornerDp: Float = 0f,
)
