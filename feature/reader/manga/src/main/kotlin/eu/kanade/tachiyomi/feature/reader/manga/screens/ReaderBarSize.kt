package eu.kanade.tachiyomi.feature.reader.manga.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState

/** The measured sizes of the reader's bars, in pixels, which what is drawn beside them keeps clear of. */
@Stable
internal class ReaderBarSize {
    var height by mutableIntStateOf(0)

    /** The height of the page number with its margins, while it shows. */
    var numberHeight by mutableIntStateOf(0)

    /** The width of the vertical page bar with its margins. */
    var sideWidth by mutableIntStateOf(0)

    var isSideShown by mutableStateOf(false)
}

/** The room the vertical bar takes at its side while it shows, with a gap for what stands beside it. */
@Composable
internal fun ReaderBarSize.besidePadding(state: MangaReaderUiState): PaddingValues.Absolute {
    val isRightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val room =
        if (isSideShown) {
            with(LocalDensity.current) { sideWidth.toDp() } + LocalTachiSpacing.current.small
        } else {
            0.dp
        }

    return if (state.settings.isVerticalSeekbarDockedLeft != isRightToLeft) {
        PaddingValues.Absolute(left = room)
    } else {
        PaddingValues.Absolute(right = room)
    }
}
