package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.TappingInvertMode

/** A rectangle of the reader in fractions of its width and height, from 0 to 1. */
data class TapZone(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val region: TapRegion,
)

fun TapZone.contains(
    x: Float,
    y: Float,
): Boolean = x in left..right && y in top..bottom

/** J2K's tapping inversion mirrors a zone across the middle of the reader. */
fun TapZone.inverted(mode: TappingInvertMode): TapZone {
    val isHorizontal = mode == TappingInvertMode.HORIZONTAL || mode == TappingInvertMode.BOTH
    val isVertical = mode == TappingInvertMode.VERTICAL || mode == TappingInvertMode.BOTH
    val horizontal = if (isHorizontal) copy(left = 1f - right, right = 1f - left) else this

    return if (isVertical) horizontal.copy(top = 1f - bottom, bottom = 1f - top) else horizontal
}
