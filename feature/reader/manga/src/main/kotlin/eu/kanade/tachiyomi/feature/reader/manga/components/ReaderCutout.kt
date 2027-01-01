package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalWindowInfo
import eu.kanade.tachiyomi.feature.reader.manga.state.CutoutBehavior
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.cutoutFor

@Composable
@ReadOnlyComposable
internal fun isWindowLandscape(): Boolean = LocalWindowInfo.current.containerSize.run { width > height }

/**
 * What the pages keep clear of. Beside visible system bars it is all of them, as in J2K. In fullscreen it is the
 * cutout, when the setting asks for it, and for a long strip only its sides: the strip scrolls through to the top of
 * the screen, where the cutout's room would stay as a black bar over the images.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun pagesInsets(state: MangaReaderUiState): WindowInsets {
    val cutout = WindowInsets.displayCutout
    val isPaged = state.readingMode.isPaged
    val isLandscape = isWindowLandscape()
    val isPadded = state.settings.cutoutFor(isLandscape) == CutoutBehavior.PAD

    return when {
        !state.settings.isFullscreen -> WindowInsets.systemBarsIgnoringVisibility.union(cutout)
        !isPaged && (isPadded || !isLandscape) -> cutout.only(WindowInsetsSides.Horizontal)
        isPaged && isPadded -> cutout
        else -> WindowInsets()
    }
}

/** Keeps the page number clear of the navigation bar and under the middle of the page, also beside the cutout. */
@Composable
internal fun pageNumberInsets(state: MangaReaderUiState): WindowInsets =
    WindowInsets.navigationBars.union(pagesInsets(state).only(WindowInsetsSides.Horizontal))
