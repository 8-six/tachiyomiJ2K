package eu.kanade.tachiyomi.feature.reader.manga.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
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

/** Whether the pages stand beside the cutout instead of under it. */
@Composable
@ReadOnlyComposable
internal fun isCutoutPadded(state: MangaReaderUiState): Boolean =
    state.settings.cutoutFor(isLandscape = isWindowLandscape()) == CutoutBehavior.PAD

/** Keeps the page number clear of the navigation bar and under the middle of the page, also beside the cutout. */
@Composable
internal fun pageNumberInsets(state: MangaReaderUiState): WindowInsets {
    val sides = if (isCutoutPadded(state)) WindowInsets.displayCutout else WindowInsets()

    return WindowInsets.navigationBars.union(sides.only(WindowInsetsSides.Horizontal))
}
