package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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
 * For what rests at the bottom of a tab page: it sits above the navigation bar and follows the bar down as it hides,
 * by moving its layer alone.
 */
@Composable
fun Modifier.bottomBarPadding(): Modifier {
    val height = LocalBottomBarPadding.current
    val hidden = LocalBottomBarHidden.current

    return padding(bottom = height).graphicsLayer { translationY = hidden() * height.toPx() }
}
