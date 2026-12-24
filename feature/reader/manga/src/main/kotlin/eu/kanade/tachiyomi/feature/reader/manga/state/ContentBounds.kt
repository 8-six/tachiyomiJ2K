package eu.kanade.tachiyomi.feature.reader.manga.state

import kotlin.math.abs
import kotlin.math.max

/** The part of a page [findContentBounds] keeps: left and top included, right and bottom excluded. */
data class ContentBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int
        get() = right - left

    val height: Int
        get() = bottom - top
}

private const val SAMPLES_PER_LINE = 64
private const val COLOR_TOLERANCE = 24
private const val MIN_KEPT_FRACTION = 0.5f

/**
 * J2K's crop borders: the rows and columns at the edges whose samples all match the top left corner's color within a
 * small tolerance are borders. Reads at most [SAMPLES_PER_LINE] pixels a line through [pixel], so it never copies the
 * page. Returns null when nothing is cropped or when the crop would drop half the page, which a mostly blank page
 * would otherwise lose.
 */
fun findContentBounds(
    width: Int,
    height: Int,
    pixel: (x: Int, y: Int) -> Int,
): ContentBounds? {
    val background = if (width > 0 && height > 0) pixel(0, 0) else null
    val isBlankRow = { y: Int -> sampled(width).all { x -> pixel(x, y).isNear(background) } }
    val top = background?.let { (0 until height).firstOrNull { y -> !isBlankRow(y) } }

    return top?.let {
        val bottom = (height - 1 downTo top).first { y -> !isBlankRow(y) } + 1
        // Only between the first and the last row with content, both read: a thin line of text would fall between
        // samples of the whole height, and every column would look blank.
        val rows = sampled(bottom - top).map { y -> top + y } + (bottom - 1)
        val isBlankColumn = { x: Int -> rows.all { y -> pixel(x, y).isNear(background) } }
        val left = (0 until width).first { x -> !isBlankColumn(x) }
        val bounds =
            ContentBounds(
                left = left,
                top = top,
                right = (width - 1 downTo left).first { x -> !isBlankColumn(x) } + 1,
                bottom = bottom,
            )
        val isWhole = bounds.width == width && bounds.height == height
        val isTooSmall = bounds.width < width * MIN_KEPT_FRACTION || bounds.height < height * MIN_KEPT_FRACTION

        bounds.takeUnless { isWhole || isTooSmall }
    }
}

private fun sampled(length: Int): IntProgression = 0 until length step max(a = 1, b = length / SAMPLES_PER_LINE)

private fun Int.isNear(other: Int?): Boolean =
    other != null && channels().zip(other.channels()).all { (mine, theirs) -> abs(mine - theirs) <= COLOR_TOLERANCE }

@Suppress("MagicNumber") // ARGB channel shifts.
private fun Int.channels(): List<Int> = listOf(shr(16) and 0xFF, shr(8) and 0xFF, and(0xFF))
