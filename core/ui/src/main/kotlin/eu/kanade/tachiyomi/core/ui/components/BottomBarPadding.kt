package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The height the bottom navigation bar covers at the bottom of the page. A tab page keeps its full height and runs
 * behind the bar: its lists take this as content padding, so hiding the bar lays nothing out again. Zero elsewhere.
 */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once per page by the shell.
val LocalBottomBarPadding = compositionLocalOf { 0.dp }

/** How far the bar has slid away, from 0 (shown) to 1 (gone). Read it in a draw or layer block, not in composition. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once per page by the shell.
val LocalBottomBarHidden = staticCompositionLocalOf<() -> Float> { { 0f } }

/**
 * How much of the bottom a solid navigation bar hides right now, zero for a floating one, which shows the page around
 * it. Read it in layout, not in composition.
 */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once per page by the shell.
val LocalBottomBarCover = staticCompositionLocalOf<() -> Dp> { { 0.dp } }

/**
 * For what rests at the bottom of a tab page: it sits above the navigation bar and follows the bar down as it hides,
 * by moving its layer alone. It stops above the [system] navigation, whose room the app's bar holds in its height.
 */
@Composable
fun Modifier.bottomBarPadding(system: WindowInsets = WindowInsets.navigationBars): Modifier {
    val height = LocalBottomBarPadding.current
    val hidden = LocalBottomBarHidden.current

    return padding(bottom = height).graphicsLayer {
        val travel = (height.toPx() - system.getBottom(this)).coerceAtLeast(0f)

        translationY = hidden() * travel
    }
}
