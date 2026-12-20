package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextAlign

/** A null mode is the series following the default mode. */
@StringRes
internal fun NovelReadingMode?.labelRes(): Int =
    when (this) {
        null -> R.string.novel_reader_mode_default
        NovelReadingMode.CONTINUOUS -> R.string.novel_reader_mode_continuous
        NovelReadingMode.CHAPTER -> R.string.novel_reader_mode_chapter
        NovelReadingMode.PAGED -> R.string.novel_reader_mode_paged
    }

@StringRes
internal fun NovelReaderTheme.labelRes(): Int =
    when (this) {
        NovelReaderTheme.APP -> R.string.novel_reader_theme_app
        NovelReaderTheme.E_INK -> R.string.novel_reader_theme_e_ink
        NovelReaderTheme.LIGHT -> R.string.novel_reader_theme_light
        NovelReaderTheme.SEPIA -> R.string.novel_reader_theme_sepia
        NovelReaderTheme.DARK -> R.string.novel_reader_theme_dark
        NovelReaderTheme.BLACK -> R.string.novel_reader_theme_black
        NovelReaderTheme.CUSTOM -> R.string.novel_reader_theme_custom
    }

@StringRes
internal fun NovelFont.labelRes(): Int =
    when (this) {
        NovelFont.SYSTEM -> R.string.novel_reader_font_system
        NovelFont.SERIF -> R.string.novel_reader_font_serif
        NovelFont.MONOSPACE -> R.string.novel_reader_font_monospace
        NovelFont.NUNITO -> R.string.novel_reader_font_nunito
    }

@StringRes
internal fun NovelTextAlign.labelRes(): Int =
    when (this) {
        NovelTextAlign.LEFT -> R.string.novel_reader_align_left
        NovelTextAlign.CENTER -> R.string.novel_reader_align_center
        NovelTextAlign.RIGHT -> R.string.novel_reader_align_right
        NovelTextAlign.JUSTIFY -> R.string.novel_reader_align_justify
    }
