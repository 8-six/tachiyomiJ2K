package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

private val ExtraSmallHeight = 600.dp

/**
 * Whether the library shows J2K's large toolbar: the setting, except in short and narrow windows,
 * such as a phone held in landscape, where J2K drops it.
 */
@Composable
@ReadOnlyComposable
internal fun isLibraryLargeToolbar(isEnabled: Boolean): Boolean {
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current

    // An unmeasured window (size zero) keeps the setting.
    val isExtraSmall =
        size != IntSize.Zero &&
            with(density) { size.height.toDp() < ExtraSmallHeight }

    return isEnabled && !isExtraSmall
}

// The scaffold's space under a floating button.
private val HopperMargin = 16.dp

/** The big title folds and stays folded, or J2K's search-only bar leaves and comes back with the scroll. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun libraryTopBarScrollBehavior(isLargeToolbar: Boolean): TopAppBarScrollBehavior =
    if (isLargeToolbar) {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    } else {
        TopAppBarDefaults.enterAlwaysScrollBehavior()
    }

// The hopper leaves at the bottom edge while the grid scrolls down and comes back on the way up.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun libraryHopperScrollBehavior() =
    FloatingToolbarDefaults.exitAlwaysScrollBehavior(exitDirection = FloatingToolbarExitDirection.Bottom)

/**
 * Takes the leaving hopper past the scaffold's margin and the [system] navigation under it. Material moves it by its
 * own height alone, which leaves it half behind the system's buttons.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun Modifier.hopperExit(
    scrollBehavior: FloatingToolbarScrollBehavior,
    system: WindowInsets = WindowInsets.navigationBars,
): Modifier =
    graphicsLayer {
        val state = scrollBehavior.state
        val fraction = if (state.offsetLimit == 0f) 0f else state.offset / state.offsetLimit

        translationY = fraction * (HopperMargin.toPx() + system.getBottom(this))
    }
