package eu.kanade.tachiyomi.feature.reader.manga.screens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The measured sizes of the reader's bars, in pixels, which what is drawn beside them keeps clear of. */
@Stable
internal class ReaderBarSize {
    var height by mutableIntStateOf(0)

    /** The width of the vertical page bar with its margins. */
    var sideWidth by mutableIntStateOf(0)

    var isSideShown by mutableStateOf(false)
}
