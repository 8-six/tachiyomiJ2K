package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State

/** How a tab's page is drawn during a fade through. */
internal data class TabFade(
    val alpha: State<Float>,
    val scale: State<Float>,
)

/**
 * J2K's fade through between tabs as values that carry on from where they are: a tab tapped back before the switch
 * ends turns both pages round in place, where a frame read from the progress of the switch made them jump and vanish.
 */
@Composable
internal fun Transition<EnterExitState>.animateTabFade(isInstant: Boolean): TabFade {
    val alpha =
        animateFloat(
            transitionSpec = {
                if (targetState == EnterExitState.Visible) {
                    enterSpec(
                        isInstant = isInstant,
                        isFresh = initialState == EnterExitState.PreEnter,
                        isGrowth = false,
                    )
                } else {
                    leaveSpec(isInstant)
                }
            },
            label = "tab alpha",
        ) { state -> if (state == EnterExitState.Visible) 1f else 0f }

    val scale =
        animateFloat(
            transitionSpec = {
                if (targetState == EnterExitState.Visible) {
                    enterSpec(isInstant = isInstant, isFresh = initialState == EnterExitState.PreEnter, isGrowth = true)
                } else {
                    leaveSpec(isInstant)
                }
            },
            label = "tab scale",
        ) { state -> if (state == EnterExitState.PreEnter) FADE_THROUGH_START_SCALE else 1f }

    return TabFade(alpha = alpha, scale = scale)
}

// A page that was on its way out comes straight back; only a new one waits for the other to leave.
private fun enterSpec(
    isInstant: Boolean,
    isFresh: Boolean,
    isGrowth: Boolean,
): FiniteAnimationSpec<Float> =
    if (isInstant) {
        snap()
    } else {
        tween(
            durationMillis = (PAGE_MILLIS - FADE_OUT_MILLIS).toInt(),
            delayMillis = if (isFresh) FADE_OUT_MILLIS.toInt() else 0,
            easing = if (isGrowth) EmphasizedDecelerate else Standard,
        )
    }

private fun leaveSpec(isInstant: Boolean): FiniteAnimationSpec<Float> =
    if (isInstant) snap() else tween(durationMillis = FADE_OUT_MILLIS.toInt(), easing = LinearEasing)
