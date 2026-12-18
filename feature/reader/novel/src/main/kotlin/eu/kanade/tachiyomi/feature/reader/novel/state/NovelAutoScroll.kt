package eu.kanade.tachiyomi.feature.reader.novel.state

/**
 * Hands-free reading speeds for the stored `novel_auto_scroll_speed` (1 to 10): the scroll modes move by a fixed number
 * of dp each second, and the paged mode turns a page on an interval that shortens as the speed rises.
 */
object NovelAutoScroll {
    private const val DP_PER_SECOND_PER_STEP = 6f
    private const val MILLIS_PER_SECOND = 1_000f
    private const val PAGE_MILLIS_AT_SPEED_ONE = 120_000L

    fun pixelsPerMilli(
        speed: Int,
        density: Float,
    ): Float =
        speed.coerceIn(NovelReaderSettings.AutoScrollSpeeds) * DP_PER_SECOND_PER_STEP * density / MILLIS_PER_SECOND

    fun pageMillis(speed: Int): Long = PAGE_MILLIS_AT_SPEED_ONE / speed.coerceIn(NovelReaderSettings.AutoScrollSpeeds)
}
