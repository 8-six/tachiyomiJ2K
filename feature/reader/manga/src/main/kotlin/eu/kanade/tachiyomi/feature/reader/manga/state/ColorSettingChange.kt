package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.reader.shared.ReaderBrightness

/** One brightness or colour setting of J2K's filter tab, saved to its J2K preference. */
sealed interface ColorSettingChange {
    data class CustomBrightnessEnabled(
        val isEnabled: Boolean,
    ) : ColorSettingChange

    data class Brightness(
        val value: Int,
    ) : ColorSettingChange

    data class ColorFilterEnabled(
        val isEnabled: Boolean,
    ) : ColorSettingChange

    /** An ARGB colour, as J2K stores `color_filter_value`. */
    data class FilterColor(
        val argb: Int,
    ) : ColorSettingChange

    data class FilterMode(
        val mode: ColorFilterMode,
    ) : ColorSettingChange

    data class Grayscale(
        val isGrayscale: Boolean,
    ) : ColorSettingChange

    data class InvertedColors(
        val isInverted: Boolean,
    ) : ColorSettingChange

    data class Hdr(
        val isHdr: Boolean,
    ) : ColorSettingChange

    data class Preset(
        val preset: ColorPreset,
    ) : ColorSettingChange

    /** Percent either way, in [ReaderColorMatrix.CONTRAST_RANGE]. */
    data class Contrast(
        val value: Int,
    ) : ColorSettingChange

    /** In [SHARPEN_RANGE]; 0 is off. */
    data class Sharpen(
        val value: Int,
    ) : ColorSettingChange

    data class LutEnabled(
        val isEnabled: Boolean,
    ) : ColorSettingChange

    /** A `.cube` file was saved as the LUT: J2K turns the LUT on with it. */
    data class LutChosen(
        val name: String,
    ) : ColorSettingChange
}

/** J2K's sharpening slider, in percent of the strongest sharpening. */
val SHARPEN_RANGE = 0..100

fun MangaReaderSettings.with(change: ColorSettingChange): MangaReaderSettings =
    when (change) {
        is ColorSettingChange.CustomBrightnessEnabled -> copy(isCustomBrightness = change.isEnabled)
        is ColorSettingChange.Brightness -> copy(customBrightness = change.value.coerceIn(ReaderBrightness.VALUES))
        is ColorSettingChange.ColorFilterEnabled -> copy(isColorFilterEnabled = change.isEnabled)
        is ColorSettingChange.FilterColor -> copy(colorFilterValue = change.argb)
        is ColorSettingChange.FilterMode -> copy(colorFilterMode = change.mode)
        is ColorSettingChange.Grayscale -> copy(isGrayscale = change.isGrayscale)
        is ColorSettingChange.InvertedColors -> copy(isColorInverted = change.isInverted)
        is ColorSettingChange.Hdr -> copy(isHdr = change.isHdr)
        is ColorSettingChange.Preset -> copy(colorPreset = change.preset)
        is ColorSettingChange.Contrast -> copy(contrast = change.value.coerceIn(ReaderColorMatrix.CONTRAST_RANGE))
        is ColorSettingChange.Sharpen -> copy(sharpen = change.value.coerceIn(SHARPEN_RANGE))
        is ColorSettingChange.LutEnabled -> copy(isLutEnabled = change.isEnabled)
        is ColorSettingChange.LutChosen -> copy(lutName = change.name, isLutEnabled = true)
    }

/** Writes SharedPreferences, so call it off the main thread. */
fun Preferences.save(change: ColorSettingChange) {
    when (change) {
        is ColorSettingChange.CustomBrightnessEnabled -> {
            customBrightness().set(change.isEnabled)
        }

        is ColorSettingChange.Brightness -> {
            customBrightnessValue().set(change.value.coerceIn(ReaderBrightness.VALUES))
        }

        is ColorSettingChange.ColorFilterEnabled -> {
            colorFilter().set(change.isEnabled)
        }

        is ColorSettingChange.FilterColor -> {
            colorFilterValue().set(change.argb)
        }

        is ColorSettingChange.FilterMode -> {
            colorFilterMode().set(change.mode.prefValue)
        }

        is ColorSettingChange.Grayscale -> {
            grayscale().set(change.isGrayscale)
        }

        is ColorSettingChange.InvertedColors -> {
            invertedColors().set(change.isInverted)
        }

        is ColorSettingChange.Hdr -> {
            readerHdr().set(change.isHdr)
        }

        is ColorSettingChange.Preset -> {
            readerColorPreset().set(change.preset.prefValue)
        }

        is ColorSettingChange.Contrast -> {
            readerContrast().set(change.value.coerceIn(ReaderColorMatrix.CONTRAST_RANGE))
        }

        is ColorSettingChange.Sharpen -> {
            readerSharpen().set(change.value.coerceIn(SHARPEN_RANGE))
        }

        is ColorSettingChange.LutEnabled -> {
            readerLutEnabled().set(change.isEnabled)
        }

        is ColorSettingChange.LutChosen -> {
            readerLutName().set(change.name)
            readerLutEnabled().set(true)
        }
    }
}

/** Replaces one 8-bit channel of an ARGB colour; [shift] is 24 for alpha, 16 red, 8 green, 0 blue. */
fun Int.withChannel(
    shift: Int,
    value: Int,
): Int {
    val cleared = this and (CHANNEL_MASK shl shift).inv()
    val channel = value and CHANNEL_MASK

    return cleared or (channel shl shift)
}

/** One 8-bit channel of an ARGB colour. */
fun Int.channel(shift: Int): Int = this.ushr(shift) and CHANNEL_MASK

private const val CHANNEL_MASK = 0xFF
