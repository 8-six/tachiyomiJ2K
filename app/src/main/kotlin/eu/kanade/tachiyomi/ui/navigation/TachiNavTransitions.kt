package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.ui.main.MainDestination

/**
 * The kind of the motion that runs, shared by the display's transition specs, which set it, and the pages,
 * which draw it. Plain fields: the specs run in composition just before the pages read them.
 */
internal class PageMotionState {
    var kind = PageMotionKind.PUSH
    private var destination: MainDestination? = null
    private var previous: MainDestination? = null

    /** Records the screen on show, so a spec can tell a Recents mode swap from a tab change. */
    fun onDestination(current: MainDestination?) {
        if (current != destination) {
            previous = destination
            destination = current
        }
    }

    fun onPush(isRoot: Boolean): ContentTransform {
        kind =
            when {
                !isRoot -> PageMotionKind.PUSH
                previous?.isRecents == true && destination?.isRecents == true -> PageMotionKind.SWAP
                else -> PageMotionKind.TAB
            }

        return PageTransform
    }

    // The gesture's commit comes through here too; keeping its kind avoids a jump mid motion.
    fun onPop(): ContentTransform {
        if (kind != PageMotionKind.PREDICTIVE) kind = PageMotionKind.POP

        return PageTransform
    }

    fun onPredictivePop(): ContentTransform {
        kind = PageMotionKind.PREDICTIVE

        return PageTransform
    }

    /** A page at rest ends the gesture, so a later back button moves as a pop. */
    fun onSettled() {
        if (kind == PageMotionKind.PREDICTIVE) kind = PageMotionKind.POP
    }
}

// The pages animate themselves in [PageMotionLayer]; the display keeps the one that leaves until its
// own animation on the entry's transition ends.
private val PageTransform: ContentTransform = EnterTransition.None togetherWith ExitTransition.None

@Composable
internal fun tachiEntryDecorators(motion: PageMotionState): List<NavEntryDecorator<NavKey>> {
    val motionDecorator =
        remember(motion) {
            NavEntryDecorator<NavKey> { entry -> PageMotionLayer(motion) { entry.Content() } }
        }

    return listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
        motionDecorator,
    )
}

/**
 * Moves one page with layer properties alone. `ModulateAlpha` applies the fade to each draw call, so no
 * full-screen offscreen layer is made: those took 28 ms a frame on a Moto G53.
 */
@Composable
private fun PageMotionLayer(
    motion: PageMotionState,
    content: @Composable () -> Unit,
) {
    val transition = LocalNavAnimatedContentScope.current.transition
    val isReduced = LocalReduceMotion.current
    val away by transition.animateFloat(
        transitionSpec = {
            if (isReduced || motion.kind == PageMotionKind.SWAP) {
                snap()
            } else {
                tween(durationMillis = PAGE_DURATION_MILLIS, easing = LinearEasing)
            }
        },
        label = "page motion",
    ) { state -> if (state == EnterExitState.Visible) 0f else 1f }

    val isSettled =
        transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible

    SideEffect(isSettled) { if (isSettled) motion.onSettled() }

    Box(
        modifier =
            Modifier.fillMaxSize().graphicsLayer {
                compositingStrategy = CompositingStrategy.ModulateAlpha

                if (away == 0f) return@graphicsLayer

                val isEntering = transition.targetState == EnterExitState.Visible
                val frame =
                    pageFrame(
                        kind = motion.kind,
                        isEntering = isEntering,
                        fraction = if (isEntering) 1f - away else away,
                    )

                alpha = frame.alpha
                translationX = frame.translationDp.dp.toPx()
                scaleX = frame.scale
                scaleY = frame.scale

                if (frame.cornerDp > 0f) {
                    shape = RoundedCornerShape(frame.cornerDp.dp)
                    clip = true
                }
            },
    ) {
        content()
    }
}
