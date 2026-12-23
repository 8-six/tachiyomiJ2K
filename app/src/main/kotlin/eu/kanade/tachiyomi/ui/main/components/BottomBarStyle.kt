package eu.kanade.tachiyomi.ui.main.components

import androidx.compose.runtime.Immutable

/** How the bottom bar looks: J2K's label mode, and whether it floats as a pill over the page's background. */
@Immutable
internal data class BottomBarStyle(
    val navLabels: Int,
    val isFloating: Boolean,
    /** J2K's badge on Browse: the installed extensions and plugins with an update. */
    val extensionUpdates: Int = 0,
)
