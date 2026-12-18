package eu.kanade.tachiyomi.feature.reader.shared

import androidx.annotation.StringRes

@StringRes
fun ReaderOrientation.labelRes(): Int =
    when (this) {
        ReaderOrientation.FREE -> R.string.reader_rotation_free
        ReaderOrientation.PORTRAIT -> R.string.reader_rotation_portrait
        ReaderOrientation.LANDSCAPE -> R.string.reader_rotation_landscape
        ReaderOrientation.LOCKED_PORTRAIT -> R.string.reader_rotation_locked_portrait
        ReaderOrientation.LOCKED_LANDSCAPE -> R.string.reader_rotation_locked_landscape
    }
