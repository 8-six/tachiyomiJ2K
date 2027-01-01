package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Where a [TachiDrawer] stands. */
@Stable
class TachiDrawerState internal constructor(
    initial: TachiDrawerStage,
) {
    internal val drag = AnchoredDraggableState(initial)

    /** The height of what shows while the drawer is closed, for the page to end above. */
    var stripHeight by mutableIntStateOf(0)
        internal set

    /** True once the drawer is open, or on its way there. */
    val isOpen: Boolean get() = drag.targetValue == TachiDrawerStage.OPEN

    /** How far down from open the drawer stands. */
    internal val offset: Float get() = if (drag.offset.isNaN()) 0f else drag.offset

    /** How far down the closed drawer stands. */
    internal val travel: Float get() = positionOf(TachiDrawerStage.STRIP)

    /** True while any of the content is in sight. */
    internal val isRevealed: Boolean by derivedStateOf {
        isOpen || drag.settledValue == TachiDrawerStage.OPEN || offset < travel
    }

    internal fun positionOf(stage: TachiDrawerStage): Float {
        val position = drag.anchors.positionOf(stage)

        return if (position.isNaN()) 0f else position
    }

    // A drawer that has no room to open stays where it is.
    internal fun rest(closed: Float) {
        drag.updateAnchors(
            newAnchors =
                DraggableAnchors {
                    TachiDrawerStage.OPEN at 0f
                    TachiDrawerStage.STRIP at closed
                },
            newTarget = drag.targetValue,
        )
    }

    internal suspend fun moveTo(
        stage: TachiDrawerStage,
        spec: AnimationSpec<Float>,
    ) {
        drag.animateTo(targetValue = stage, animationSpec = spec)
    }

    internal companion object {
        val Saver: Saver<TachiDrawerState, TachiDrawerStage> =
            Saver(save = { state -> state.drag.settledValue }, restore = ::TachiDrawerState)
    }
}

/** A drawer that starts closed and is found as it was left. */
@Composable
fun rememberTachiDrawerState(initial: TachiDrawerStage = TachiDrawerStage.STRIP): TachiDrawerState =
    rememberSaveable(saver = TachiDrawerState.Saver) { TachiDrawerState(initial) }
