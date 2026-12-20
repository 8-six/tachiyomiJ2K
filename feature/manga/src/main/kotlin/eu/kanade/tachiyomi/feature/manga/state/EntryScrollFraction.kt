package eu.kanade.tachiyomi.feature.manga.state

import kotlin.math.roundToInt

/** The thumb's position down the list, from the first visible item and how far it has scrolled past. */
internal fun scrollFraction(
    index: Int,
    offsetFraction: Float,
    itemCount: Int,
): Float {
    if (itemCount <= 1) return 0f

    val position = index + offsetFraction.coerceIn(minimumValue = 0f, maximumValue = 1f)

    return (position / (itemCount - 1)).coerceIn(minimumValue = 0f, maximumValue = 1f)
}

/** The list item under a thumb dragged to [fraction] of the list. */
internal fun scrollIndexForFraction(
    fraction: Float,
    itemCount: Int,
): Int {
    if (itemCount <= 1) return 0

    val value = fraction.coerceIn(minimumValue = 0f, maximumValue = 1f)

    return (value * (itemCount - 1)).roundToInt().coerceIn(minimumValue = 0, maximumValue = itemCount - 1)
}
