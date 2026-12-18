package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

private val ExtraSmallHeight = 600.dp
private val ExtraSmallWidth = 720.dp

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
            with(density) { size.height.toDp() < ExtraSmallHeight && size.width.toDp() < ExtraSmallWidth }

    return isEnabled && !isExtraSmall
}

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
