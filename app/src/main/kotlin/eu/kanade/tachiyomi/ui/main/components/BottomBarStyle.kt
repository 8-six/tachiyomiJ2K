package eu.kanade.tachiyomi.ui.main.components

import androidx.compose.runtime.Immutable

/** How the bottom bar looks: J2K's label mode, and whether it floats as a pill over the page's background. */
@Immutable
internal data class BottomBarStyle(
    val navLabels: Int,
    val isFloating: Boolean = false,
)
