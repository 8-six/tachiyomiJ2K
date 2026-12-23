package eu.kanade.tachiyomi.ui.main

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** What the shell's navigation takes from a page: whether the one appearing now sits beside it, and how much. */
internal data class NavigationSpace(
    val isPageWithNavigation: Boolean,
    /** The side rail's width. */
    val start: Dp = 0.dp,
    /** The bottom bar's height. */
    val bottom: Dp = 0.dp,
)

@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Each navigation entry reads it.
internal val LocalNavigationSpace = compositionLocalOf { NavigationSpace(isPageWithNavigation = false) }

/**
 * Leaves room for the bottom bar or the side rail beside a page that appeared with one. The page decides once: a tab
 * page keeps its size while the navigation slides away for a full page, and that page starts at full size, so neither
 * jumps mid transition.
 */
@Composable
internal fun Modifier.navigationSpace(): Modifier {
    val space = LocalNavigationSpace.current
    val hasNavigation = remember { space.isPageWithNavigation }

    if (!hasNavigation) return this

    val room = PaddingValues(start = space.start, bottom = space.bottom)

    return padding(room).consumeWindowInsets(room)
}
