package eu.kanade.tachiyomi.ui.reader.novel

// 8SIX -->

/**
 * The pace of auto scroll. One speed setting drives both modes: continuous scroll moves [dpPerSecond], and paged mode
 * turns a page every [pageMillis], so a page lasts about as long as scrolling through it would.
 */
class NovelAutoScroll(
    speed: Int,
) {
    val speed = speed.coerceIn(MIN_SPEED, MAX_SPEED)

    val dpPerSecond: Float get() = speed * DP_PER_SECOND_PER_STEP

    val pageMillis: Long get() = PAGE_MILLIS_AT_ONE / speed

    private var remainder = 0f

    /** Whole pixels to scroll for a frame of [frameNanos], carrying the fraction to the next frame. */
    fun pixels(
        frameNanos: Long,
        density: Float,
    ): Int {
        // A long frame (the app was paused) must not jump
        val seconds = frameNanos.coerceIn(0, MAX_FRAME_NANOS) / 1_000_000_000f
        val exact = dpPerSecond * density * seconds + remainder
        val whole = exact.toInt()
        remainder = exact - whole
        return whole
    }

    companion object {
        const val MIN_SPEED = 1
        const val MAX_SPEED = 20
        const val DEFAULT_SPEED = 4
        private const val DP_PER_SECOND_PER_STEP = 3f
        private const val PAGE_MILLIS_AT_ONE = 240_000L
        private const val MAX_FRAME_NANOS = 100_000_000L
    }
}
// 8SIX <--
