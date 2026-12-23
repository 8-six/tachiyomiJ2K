package eu.kanade.tachiyomi.feature.reader.manga.screens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** The measured height of the bottom bar, in pixels, which the controls above it keep clear of. */
@Stable
internal class ReaderBarSize {
    var height by mutableIntStateOf(0)
}
