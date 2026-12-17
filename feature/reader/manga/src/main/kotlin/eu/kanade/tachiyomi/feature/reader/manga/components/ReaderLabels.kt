package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.core.designsystem.R as DesignR

@StringRes
internal fun ReadingMode.labelRes(): Int =
    when (this) {
        ReadingMode.LEFT_TO_RIGHT -> R.string.manga_reader_mode_left_to_right
        ReadingMode.RIGHT_TO_LEFT -> R.string.manga_reader_mode_right_to_left
        ReadingMode.VERTICAL -> R.string.manga_reader_mode_vertical
        ReadingMode.WEBTOON -> R.string.manga_reader_mode_webtoon
        ReadingMode.CONTINUOUS_VERTICAL -> R.string.manga_reader_mode_continuous_vertical
    }

@DrawableRes
internal fun ReadingMode.iconRes(): Int =
    when (this) {
        ReadingMode.LEFT_TO_RIGHT -> DesignR.drawable.ic_reader_ltr_24dp
        ReadingMode.RIGHT_TO_LEFT -> DesignR.drawable.ic_reader_rtl_24dp
        ReadingMode.VERTICAL -> DesignR.drawable.ic_reader_vertical_24dp
        ReadingMode.WEBTOON -> DesignR.drawable.ic_reader_webtoon_24dp
        ReadingMode.CONTINUOUS_VERTICAL -> DesignR.drawable.ic_reader_continuous_vertical_24dp
    }

@StringRes
internal fun ReaderOrientation.labelRes(): Int =
    when (this) {
        ReaderOrientation.FREE -> R.string.manga_reader_rotation_free
        ReaderOrientation.PORTRAIT -> R.string.manga_reader_rotation_portrait
        ReaderOrientation.LANDSCAPE -> R.string.manga_reader_rotation_landscape
        ReaderOrientation.LOCKED_PORTRAIT -> R.string.manga_reader_rotation_locked_portrait
        ReaderOrientation.LOCKED_LANDSCAPE -> R.string.manga_reader_rotation_locked_landscape
    }
