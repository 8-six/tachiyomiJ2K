package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

private const val FADE_OUT_MILLIS = 90
private const val FADE_IN_MILLIS = 210
private const val FADE_THROUGH_START_SCALE = 0.92f

/**
 * The Material "fade through" for content that has no strong tie to the content it replaces, such as
 * one library layout giving way to another: the old content fades out first, then the new content
 * fades in while it grows from 92% of its size.
 */
internal fun libraryFadeThrough(): ContentTransform {
    val enter =
        fadeIn(tween(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS, easing = LinearOutSlowInEasing)) +
            scaleIn(
                animationSpec = tween(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS, easing = LinearOutSlowInEasing),
                initialScale = FADE_THROUGH_START_SCALE,
            )

    return enter togetherWith fadeOut(tween(FADE_OUT_MILLIS, easing = FastOutLinearInEasing))
}

private const val DRAWER_ENTER_MILLIS = 400
private const val DRAWER_EXIT_MILLIS = 200
private const val DRAWER_FADE_MILLIS = 150

// J2K's Motion tokens: a sheet enters on emphasized decelerate in 400 ms and leaves on emphasized accelerate in 200 ms.
private val EmphasizedDecelerate = CubicBezierEasing(a = 0.05f, b = 0.7f, c = 0.1f, d = 1f)
private val EmphasizedAccelerate = CubicBezierEasing(a = 0.3f, b = 0f, c = 0.8f, d = 0.15f)

internal fun libraryDrawerEnter(): EnterTransition =
    slideInVertically(tween(DRAWER_ENTER_MILLIS, easing = EmphasizedDecelerate)) { height -> height } +
        fadeIn(tween(DRAWER_FADE_MILLIS))

internal fun libraryDrawerExit(): ExitTransition =
    slideOutVertically(tween(DRAWER_EXIT_MILLIS, easing = EmphasizedAccelerate)) { height -> height } +
        fadeOut(tween(DRAWER_FADE_MILLIS))
