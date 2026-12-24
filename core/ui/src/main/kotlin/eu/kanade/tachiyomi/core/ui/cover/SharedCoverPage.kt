package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced

/** A page whose covers can fly: [scope] is how it enters and leaves. */
@Stable
class SharedCoverPage(
    val scope: AnimatedVisibilityScope,
) {
    /** The page inside its own motion, so a cover's place is where it lies once the page is at rest. */
    internal var coordinates: LayoutCoordinates? = null

    /** The page that is here to stay, whether it still comes in or not. */
    internal val isArriving: Boolean
        get() = scope.transition.targetState == EnterExitState.Visible
}

/** Goes on the whole page, after the layer that moves it. The page must fill the host. */
fun Modifier.sharedCoverPage(page: SharedCoverPage): Modifier = onPlaced { page.coordinates = it }

/** The page a cover is on. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once per page by the shell.
val LocalSharedCoverPage = staticCompositionLocalOf<SharedCoverPage?> { null }
