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

/** Grayscale, the colour preset, contrast and inverted colours as one matrix, or null when all are off. */
fun MangaReaderSettings.pageColorMatrix(): ColorMatrix? =
    ReaderColorMatrix
        .build(isGrayscale = isGrayscale, isInverted = isColorInverted, preset = colorPreset, contrast = contrast)
        ?.let(::ColorMatrix)
