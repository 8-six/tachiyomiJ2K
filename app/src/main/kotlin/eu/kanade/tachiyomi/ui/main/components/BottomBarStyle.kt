package eu.kanade.tachiyomi.ui.main.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.ui.main.MainBadges

/** How the bottom bar looks: J2K's label mode, whether it floats as a pill over the page, and its marks. */
@Immutable
internal data class BottomBarStyle(
    val navLabels: Int,
    val isFloating: Boolean = false,
    val badges: MainBadges = MainBadges(),
)
