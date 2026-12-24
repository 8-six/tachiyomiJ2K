package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.MutableWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * Keeps a page where it is while the reader has the system bars away: the page behind it is drawn during the way back,
 * before they return, and would otherwise move by their height as they do. It pads by what the bars are not taking
 * now, so it is nothing while they show, and none for what the shell's navigation already takes or for the camera's
 * cutout, which pages keep clear of themselves. The padding consumes no inset: the page's own still counts what is
 * shown.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Modifier.keepBarSpace(): Modifier {
    val taken = remember { MutableWindowInsets() }
    val always = WindowInsets.systemBarsIgnoringVisibility.exclude(taken)
    val shown = WindowInsets.systemBars.union(WindowInsets.displayCutout).exclude(taken)

    return onConsumedWindowInsetsChanged { consumed -> taken.insets = consumed }
        .padding(always.exclude(shown).asPaddingValues())
}
