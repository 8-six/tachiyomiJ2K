package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import kotlin.math.abs

/** J2K's custom brightness slider range; below 0 the screen stays at its minimum under a black overlay. */
val CUSTOM_BRIGHTNESS_RANGE = -75..100

private const val PERCENT = 100f
private const val MIN_WINDOW_BRIGHTNESS = 0.01f
private const val DIM_STEP = 2.56
private const val CHANNEL_MAX = 255f
private const val LUMA_RED = 0.213f
private const val LUMA_GREEN = 0.715f
private const val LUMA_BLUE = 0.072f
private const val MATRIX_COLUMNS = 5
private const val OFFSET_COLUMN = 4

/** The window's screen brightness in 0..1, or null to keep the system brightness. */
fun MangaReaderSettings.windowBrightness(): Float? {
    val value = customBrightness.coerceIn(CUSTOM_BRIGHTNESS_RANGE)

    return when {
        !isCustomBrightness || value == 0 -> null
        value > 0 -> value / PERCENT
        else -> MIN_WINDOW_BRIGHTNESS
    }
}

/** The black overlay's alpha in 0..1 for a negative brightness, as J2K computes it. */
fun MangaReaderSettings.dimAlpha(): Float {
    val value = customBrightness.coerceIn(CUSTOM_BRIGHTNESS_RANGE)

    return if (isCustomBrightness && value < 0) (abs(value) * DIM_STEP).toInt() / CHANNEL_MAX else 0f
}

/** The colour the filter overlay draws with [colorFilterMode], or null when it is off or fully transparent. */
fun MangaReaderSettings.filterColor(): Color? =
    Color(colorFilterValue).takeIf { color -> isColorFilterEnabled && color.alpha > 0f }

/**
 * Grayscale and inverted colours as one matrix, so both cost a single filter on the page draw. Grayscale keeps the
 * luminance weights of J2K's matrix; inverting a gray value is the same in either order.
 */
fun MangaReaderSettings.pageColorMatrix(): ColorMatrix? {
    if (!isGrayscale && !isColorInverted) return null

    val sign = if (isColorInverted) -1f else 1f
    val offset = if (isColorInverted) CHANNEL_MAX else 0f
    val row: (Int) -> FloatArray = { channel ->
        if (isGrayscale) {
            floatArrayOf(sign * LUMA_RED, sign * LUMA_GREEN, sign * LUMA_BLUE, 0f, offset)
        } else {
            FloatArray(size = MATRIX_COLUMNS) { column ->
                when (column) {
                    channel -> sign
                    OFFSET_COLUMN -> offset
                    else -> 0f
                }
            }
        }
    }

    return ColorMatrix(row(0) + row(1) + row(2) + floatArrayOf(0f, 0f, 0f, 1f, 0f))
}
