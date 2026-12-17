package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.TappingInvertMode

private const val THIRD = 0.33f
private const val TWO_THIRDS = 0.66f

/** J2K's tap zone layouts, picked by `reader_navigation_mode_pager` and `reader_navigation_mode_webtoon`. */
enum class TapNavigation(
    val zones: List<TapZone>,
) {
    /** Previous on the top and left, next on the right and bottom, menu in the middle. */
    L_SHAPED(
        zones =
            listOf(
                TapZone(left = 0f, top = THIRD, right = THIRD, bottom = TWO_THIRDS, region = TapRegion.PREVIOUS),
                TapZone(left = 0f, top = 0f, right = 1f, bottom = THIRD, region = TapRegion.PREVIOUS),
                TapZone(left = TWO_THIRDS, top = THIRD, right = 1f, bottom = TWO_THIRDS, region = TapRegion.NEXT),
                TapZone(left = 0f, top = TWO_THIRDS, right = 1f, bottom = 1f, region = TapRegion.NEXT),
            ),
    ),

    /** Menu on top, previous on the left column, next everywhere else. */
    KINDLISH(
        zones =
            listOf(
                TapZone(left = THIRD, top = THIRD, right = 1f, bottom = 1f, region = TapRegion.NEXT),
                TapZone(left = 0f, top = THIRD, right = THIRD, bottom = 1f, region = TapRegion.PREVIOUS),
            ),
    ),

    /** Next on both side columns, previous at the bottom center. */
    EDGE(
        zones =
            listOf(
                TapZone(left = 0f, top = 0f, right = THIRD, bottom = 1f, region = TapRegion.NEXT),
                TapZone(left = THIRD, top = TWO_THIRDS, right = TWO_THIRDS, bottom = 1f, region = TapRegion.PREVIOUS),
                TapZone(left = TWO_THIRDS, top = 0f, right = 1f, bottom = 1f, region = TapRegion.NEXT),
            ),
    ),

    /** The left and right columns move toward their side of the screen. */
    RIGHT_AND_LEFT(
        zones =
            listOf(
                TapZone(left = 0f, top = 0f, right = THIRD, bottom = 1f, region = TapRegion.LEFT),
                TapZone(left = TWO_THIRDS, top = 0f, right = 1f, bottom = 1f, region = TapRegion.RIGHT),
            ),
    ),

    /** Every tap toggles the menu. */
    DISABLED(zones = emptyList()),
    ;

    /** The region under a tap at [x] and [y], fractions of the reader size; outside every zone is the menu. */
    fun regionAt(
        x: Float,
        y: Float,
        invert: TappingInvertMode,
    ): TapRegion = zones.firstOrNull { zone -> zone.inverted(invert).contains(x = x, y = y) }?.region ?: TapRegion.MENU

    companion object {
        /**
         * J2K numbers the layouts from 1 in this order; mode 0 is the viewer default: L-shaped for vertical readers,
         * right and left for horizontal pagers.
         */
        fun forMode(
            navigationMode: Int,
            readingMode: ReadingMode,
        ): TapNavigation = entries.getOrNull(navigationMode - 1) ?: defaultFor(readingMode)

        private fun defaultFor(readingMode: ReadingMode): TapNavigation =
            when (readingMode) {
                ReadingMode.LEFT_TO_RIGHT,
                ReadingMode.RIGHT_TO_LEFT,
                -> RIGHT_AND_LEFT

                ReadingMode.VERTICAL,
                ReadingMode.WEBTOON,
                ReadingMode.CONTINUOUS_VERTICAL,
                -> L_SHAPED
            }
    }
}
