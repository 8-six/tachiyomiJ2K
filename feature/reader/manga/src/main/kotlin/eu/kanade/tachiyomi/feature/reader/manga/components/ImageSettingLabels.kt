package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorFilterMode
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorPreset
import eu.kanade.tachiyomi.feature.reader.manga.state.PageLayout
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.ZoomStart
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

@StringRes
internal fun PageLayout.labelRes(): Int =
    when (this) {
        PageLayout.SINGLE_PAGE -> R.string.manga_reader_layout_single
        PageLayout.DOUBLE_PAGES -> R.string.manga_reader_layout_double
        PageLayout.AUTOMATIC -> R.string.manga_reader_layout_automatic
        PageLayout.SPLIT_PAGES -> R.string.manga_reader_layout_split
    }

@StringRes
internal fun PageScale.labelRes(): Int =
    when (this) {
        PageScale.FIT_SCREEN -> R.string.manga_reader_scale_fit_screen
        PageScale.STRETCH -> R.string.manga_reader_scale_stretch
        PageScale.FIT_WIDTH -> R.string.manga_reader_scale_fit_width
        PageScale.FIT_HEIGHT -> R.string.manga_reader_scale_fit_height
        PageScale.ORIGINAL -> R.string.manga_reader_scale_original
        PageScale.SMART_FIT -> R.string.manga_reader_scale_smart_fit
    }

@StringRes
internal fun ZoomStart.labelRes(): Int =
    when (this) {
        ZoomStart.AUTOMATIC -> R.string.manga_reader_zoom_automatic
        ZoomStart.LEFT -> R.string.manga_reader_zoom_left
        ZoomStart.RIGHT -> R.string.manga_reader_zoom_right
        ZoomStart.CENTER -> R.string.manga_reader_zoom_center
    }

@StringRes
internal fun ColorFilterMode.labelRes(): Int =
    when (this) {
        ColorFilterMode.DEFAULT -> SharedR.string.reader_default
        ColorFilterMode.MULTIPLY -> R.string.manga_reader_blend_multiply
        ColorFilterMode.SCREEN -> R.string.manga_reader_blend_screen
        ColorFilterMode.OVERLAY -> R.string.manga_reader_blend_overlay
        ColorFilterMode.LIGHTEN -> R.string.manga_reader_blend_lighten
        ColorFilterMode.DARKEN -> R.string.manga_reader_blend_darken
    }

@StringRes
internal fun ColorPreset.labelRes(): Int =
    when (this) {
        ColorPreset.NONE -> R.string.manga_reader_color_preset_none
        ColorPreset.SEPIA -> R.string.manga_reader_color_preset_sepia
        ColorPreset.WARM -> R.string.manga_reader_color_preset_warm
        ColorPreset.COOL -> R.string.manga_reader_color_preset_cool
        ColorPreset.DARK_PAGES -> R.string.manga_reader_color_preset_dark_pages
    }
