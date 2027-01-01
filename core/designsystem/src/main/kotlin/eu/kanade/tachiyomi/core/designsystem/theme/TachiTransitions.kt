package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.IntOffset

private const val FADE_OUT_MILLIS = 90
private const val FADE_IN_MILLIS = 210
private const val FADE_THROUGH_START_SCALE = 0.92f
private const val BAR_SWAP_MILLIS = 150
private const val COUNT_ROLL_MILLIS = 150
private const val SHEET_ENTER_MILLIS = 400
private const val SHEET_EXIT_MILLIS = 200
private const val BAR_ENTER_MILLIS = 200
private const val BAR_EXIT_MILLIS = 150

// A few frames for one bar to settle over another before that one leaves.
private const val BAR_SETTLE_MILLIS = 50

// The Material 3 emphasized curves: a sheet decelerates in and accelerates out.
private val EmphasizedDecelerate = CubicBezierEasing(a = 0.05f, b = 0.7f, c = 0.1f, d = 1f)
private val EmphasizedAccelerate = CubicBezierEasing(a = 0.3f, b = 0f, c = 0.8f, d = 0.15f)

/**
 * The Material "fade through" for content that has no strong tie to the content it replaces: the old
 * content fades out first, then the new content fades in while it grows from 92% of its size. With
 * [isReduced] set, which reads [LocalReduceMotion], the content swaps with no motion.
 */
fun tachiFadeThrough(isReduced: Boolean): ContentTransform {
    if (isReduced) return EnterTransition.None togetherWith ExitTransition.None

    val settle = tween<Float>(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS, easing = LinearOutSlowInEasing)
    val enter = fadeIn(settle) + scaleIn(animationSpec = settle, initialScale = FADE_THROUGH_START_SCALE)

    return enter togetherWith fadeOut(tween(FADE_OUT_MILLIS, easing = FastOutLinearInEasing))
}

/**
 * One bar's content for another's with the same places, such as a page's own and its selection's. Both fade at once and
 * none of them grows, so the bar never goes empty and its buttons stay where they are.
 */
fun tachiBarSwap(isReduced: Boolean): ContentTransform {
    if (isReduced) return EnterTransition.None togetherWith ExitTransition.None

    val fade = tween<Float>(BAR_SWAP_MILLIS, easing = LinearEasing)

    return fadeIn(fade) togetherWith fadeOut(fade)
}

/** A counter that rolls: the new number slides in from below when [isUp], from above when it goes down. */
fun tachiCountRoll(
    isUp: Boolean,
    isReduced: Boolean,
): ContentTransform {
    if (isReduced) return EnterTransition.None togetherWith ExitTransition.None

    val direction = if (isUp) 1 else -1
    val move = tween<IntOffset>(durationMillis = COUNT_ROLL_MILLIS)
    val fade = tween<Float>(durationMillis = COUNT_ROLL_MILLIS)
    val enter = slideInVertically(move) { height -> direction * height } + fadeIn(fade)
    val exit = slideOutVertically(move) { height -> -direction * height } + fadeOut(fade)

    return enter togetherWith exit
}

/** Rows that open under what was tapped, taking their room as they come. */
@Composable
@ReadOnlyComposable
fun tachiUnfoldEnter(): EnterTransition {
    val motion = MaterialTheme.motionScheme

    return expandVertically(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec())
}

/** The way back of [tachiUnfoldEnter]. */
@Composable
@ReadOnlyComposable
fun tachiFoldExit(): ExitTransition {
    val motion = MaterialTheme.motionScheme

    return shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
}

/** The slide of a sheet that stays composed: in on emphasized decelerate and out on accelerate, as J2K's tokens. */
fun tachiSheetSlideSpec(
    isEntering: Boolean,
    isReduced: Boolean,
): TweenSpec<Float> =
    when {
        isReduced -> tween(durationMillis = 0)
        isEntering -> tween(SHEET_ENTER_MILLIS, easing = EmphasizedDecelerate)
        else -> tween(SHEET_EXIT_MILLIS, easing = EmphasizedAccelerate)
    }

/**
 * The bottom navigation slides up from below, as J2K's does; [isReduced] shows it at once. With [isHandOver] it comes
 * back over the actions that took its place, and stays solid so the page never shows between the two.
 */
fun tachiBottomBarEnter(
    isReduced: Boolean,
    isHandOver: Boolean = false,
): EnterTransition {
    if (isReduced) return EnterTransition.None

    val slide = slideInVertically(tween(BAR_ENTER_MILLIS, easing = EmphasizedDecelerate)) { height -> height }

    return if (isHandOver) slide else slide + fadeIn(tween(BAR_ENTER_MILLIS / 2))
}

/**
 * The bottom navigation slides down out of the way, gone before its icons reach the system's buttons. With [isHandOver]
 * it stays solid and uncovers the actions that take its place.
 */
fun tachiBottomBarExit(
    isReduced: Boolean,
    isHandOver: Boolean = false,
): ExitTransition {
    if (isReduced) return ExitTransition.None

    val slide = slideOutVertically(tween(BAR_EXIT_MILLIS, easing = EmphasizedAccelerate)) { height -> height }

    return if (isHandOver) slide else slide + fadeOut(tween(BAR_EXIT_MILLIS / 2))
}

/**
 * The actions on a selection rise from the bottom, always solid. What another bar already covers of them, [covered]
 * pixels, needs no rise: they wait behind it until it slides away.
 */
fun tachiSelectionBarEnter(
    isReduced: Boolean,
    covered: () -> Int,
): EnterTransition =
    if (isReduced) {
        EnterTransition.None
    } else {
        slideInVertically(tween(BAR_ENTER_MILLIS, easing = EmphasizedDecelerate)) { height ->
            (height - covered()).coerceAtLeast(0)
        }
    }

/** The way back of [tachiSelectionBarEnter]: the actions stay solid until the bar that covers them is in its place. */
fun tachiSelectionBarExit(
    isReduced: Boolean,
    covered: () -> Int,
): ExitTransition =
    if (isReduced) {
        fadeOut(snap(delayMillis = BAR_SETTLE_MILLIS))
    } else {
        val hold = BAR_ENTER_MILLIS + BAR_SETTLE_MILLIS
        val slide =
            slideOutVertically(tween(hold, easing = EmphasizedAccelerate)) { height ->
                (height - covered()).coerceAtLeast(0)
            }

        slide + fadeOut(snap(delayMillis = hold))
    }

/** The bottom bar's own timing, for what rests on it and moves with it. */
fun tachiBottomBarSlideSpec(
    isShown: Boolean,
    isReduced: Boolean,
): FiniteAnimationSpec<Float> =
    when {
        isReduced -> snap()
        isShown -> tween(BAR_ENTER_MILLIS, easing = EmphasizedDecelerate)
        else -> tween(BAR_EXIT_MILLIS, easing = EmphasizedAccelerate)
    }

/** The side rail slides in from the start edge, as the bottom bar slides up. */
fun tachiSideRailEnter(
    isReduced: Boolean,
    isRightToLeft: Boolean,
): EnterTransition =
    if (isReduced) {
        EnterTransition.None
    } else {
        slideInHorizontally(tween(BAR_ENTER_MILLIS, easing = EmphasizedDecelerate)) { width ->
            if (isRightToLeft) width else -width
        }
    }

/** The side rail slides out past the start edge. */
fun tachiSideRailExit(
    isReduced: Boolean,
    isRightToLeft: Boolean,
): ExitTransition =
    if (isReduced) {
        ExitTransition.None
    } else {
        slideOutHorizontally(tween(BAR_EXIT_MILLIS, easing = EmphasizedAccelerate)) { width ->
            if (isRightToLeft) width else -width
        }
    }
