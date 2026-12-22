package eu.kanade.tachiyomi.feature.reader.manga.state

import kotlin.math.abs

private const val MIN_SIDE = 50
private const val EDGE_INSET = 5
private const val SIDE_INSET = 0.0275
private const val CLOSE = 30
private const val WHITE_SUM = 740
private const val DARK_CHANNEL = 40
private const val MOSTLY_WHITE_CORNERS = 3

// Where the ring holds the top right point.
private const val RIGHT_CORNER = 2

/**
 * J2K's smart background: the ARGB colour a page's margins suggest, or null to keep the reader's light colour. Margins
 * of one colour give that colour, mostly white corners keep the light one, and dark corners give their dark.
 */
internal fun smartBackground(
    width: Int,
    height: Int,
    pixel: (x: Int, y: Int) -> Int,
): Int? {
    if (width < MIN_SIDE || height < MIN_SIDE) return null

    val left = (width * SIDE_INSET).toInt()
    val right = width - 1 - left
    val bottom = height - EDGE_INSET
    val middle = width / 2
    // Around the page, so each colour is compared with its neighbour.
    val ring =
        listOf(
            pixel(left, EDGE_INSET),
            pixel(middle, EDGE_INSET),
            pixel(right, EDGE_INSET),
            pixel(right, bottom),
            pixel(middle, bottom),
            pixel(left, bottom),
        )
    val corners = listOf(ring[0], ring[RIGHT_CORNER], ring[RIGHT_CORNER + 1], ring.last())
    val isOneColour = ring.zipWithNext().all { (first, second) -> isClose(first, second) } && !isWhite(ring[0])
    val isLight = corners.count(::isWhite) >= MOSTLY_WHITE_CORNERS

    return when {
        isOneColour -> ring[0]

        isLight -> null

        // Two dark points along the top, as J2K asks of the side it takes the colour from.
        isDark(ring[0]) && ring.drop(1).any(::isDark) -> ring[0]

        isDark(ring[RIGHT_CORNER]) && ring.drop(RIGHT_CORNER + 1).any(::isDark) -> ring[RIGHT_CORNER]

        else -> null
    }
}

private fun red(argb: Int): Int = argb shr RED_SHIFT and CHANNEL

private fun green(argb: Int): Int = argb shr GREEN_SHIFT and CHANNEL

private fun blue(argb: Int): Int = argb and CHANNEL

private fun isWhite(argb: Int): Boolean = red(argb) + green(argb) + blue(argb) > WHITE_SUM

private fun isDark(argb: Int): Boolean = maxOf(a = red(argb), b = green(argb), c = blue(argb)) < DARK_CHANNEL

private fun isClose(
    first: Int,
    second: Int,
): Boolean =
    abs(red(first) - red(second)) < CLOSE &&
        abs(green(first) - green(second)) < CLOSE &&
        abs(blue(first) - blue(second)) < CLOSE

private const val CHANNEL = 0xFF
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
