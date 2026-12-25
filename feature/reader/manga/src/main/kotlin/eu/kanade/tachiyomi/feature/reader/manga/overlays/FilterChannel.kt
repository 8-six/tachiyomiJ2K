package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.reader.manga.R

/** Shifts of the ARGB channels in J2K's slider order: red, green, blue, then alpha. */
internal enum class FilterChannel(
    val shift: Int,
    @param:StringRes val nameRes: Int,
) {
    RED(shift = 16, nameRes = R.string.manga_reader_red),
    GREEN(shift = 8, nameRes = R.string.manga_reader_green),
    BLUE(shift = 0, nameRes = R.string.manga_reader_blue),
    ALPHA(shift = 24, nameRes = R.string.manga_reader_alpha),
}
