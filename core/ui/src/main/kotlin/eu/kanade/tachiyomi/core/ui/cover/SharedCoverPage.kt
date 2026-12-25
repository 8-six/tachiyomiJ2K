package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced

/** A page whose covers can fly. */
@Stable
class SharedCoverPage(
    scope: AnimatedVisibilityScope?,
    /**
     * While a finger drags the page away: a motion over the page's own time, at the pace of the drag. A spring is
     * nearly there after a third of its time, so the cover would land with the finger still down. Null while the page
     * moves by itself.
     */
    internal val dragSpec: (Easing) -> FiniteAnimationSpec<Float>? = { null },
) {
    /** How the page enters and leaves, or null while it is kept under another one: its covers cannot fly then. */
    var scope by mutableStateOf(scope)

    /** How much of the page shows while it fades in or out; 1 at rest. Read it where the page is drawn. */
    var opacity: () -> Float by mutableStateOf({ 1f })

    /** The page inside its own motion, so a cover's place is where it lies once the page is at rest. */
    internal var coordinates: LayoutCoordinates? = null

    /** The page that is here to stay, whether it still comes in or not. */
    internal val isArriving: Boolean
        get() = scope?.run { transition.targetState } == EnterExitState.Visible
}

/** Goes on the whole page, after the layer that moves it. The page must fill the host. */
fun Modifier.sharedCoverPage(page: SharedCoverPage): Modifier = onPlaced { page.coordinates = it }

/** The page a cover is on. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once per page by the shell.
val LocalSharedCoverPage = staticCompositionLocalOf<SharedCoverPage?> { null }
