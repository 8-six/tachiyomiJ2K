package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
