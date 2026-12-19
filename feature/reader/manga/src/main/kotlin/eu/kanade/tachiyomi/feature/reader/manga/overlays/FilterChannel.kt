package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.reader.manga.R

/** Shifts of the ARGB channels in J2K's slider order: red, green, blue, then alpha. */
internal enum class FilterChannel(
    val shift: Int,
    @param:StringRes val initialRes: Int,
    @param:StringRes val nameRes: Int,
) {
    RED(shift = 16, initialRes = R.string.manga_reader_red_initial, nameRes = R.string.manga_reader_red),
    GREEN(shift = 8, initialRes = R.string.manga_reader_green_initial, nameRes = R.string.manga_reader_green),
    BLUE(shift = 0, initialRes = R.string.manga_reader_blue_initial, nameRes = R.string.manga_reader_blue),
    ALPHA(shift = 24, initialRes = R.string.manga_reader_alpha_initial, nameRes = R.string.manga_reader_alpha),
}
