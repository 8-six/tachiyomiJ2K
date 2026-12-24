package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Keeps a page where it is while the reader has the system bars away: the page behind it is drawn during the way back,
 * before they return, and would otherwise move by their height as they do. It pads by what the bars are not taking
 * now, so it is nothing while they show. The padding consumes no inset: the page's own still counts what is shown.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Modifier.keepBarSpace(): Modifier =
    padding(WindowInsets.systemBarsIgnoringVisibility.exclude(WindowInsets.systemBars).asPaddingValues())
