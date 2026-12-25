package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import eu.kanade.tachiyomi.feature.reader.shared.ReaderBrightness

/** J2K's custom brightness, from its two preferences. */
val MangaReaderSettings.brightness: ReaderBrightness
    get() = ReaderBrightness(isCustom = isCustomBrightness, value = customBrightness.coerceIn(ReaderBrightness.VALUES))

/** The colour the filter overlay draws with [colorFilterMode], or null when it is off or fully transparent. */
fun MangaReaderSettings.filterColor(): Color? =
    Color(colorFilterValue).takeIf { color -> isColorFilterEnabled && color.alpha > 0f }

/** Grayscale, the colour preset, contrast and inverted colours as one matrix, or null when all are off. */
fun MangaReaderSettings.pageColorMatrix(): ColorMatrix? =
    ReaderColorMatrix
        .build(isGrayscale = isGrayscale, isInverted = isColorInverted, preset = colorPreset, contrast = contrast)
        ?.let(::ColorMatrix)
