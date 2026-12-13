package eu.kanade.tachiyomi.util.view

import android.animation.ValueAnimator
import android.graphics.Path
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import androidx.compose.animation.core.CubicBezierEasing
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import uy.kohesive.injekt.injectLazy

// 8SIX -->

/**
 * Material 3 easing and duration tokens, shared by the Views and Compose so every animation of the app moves the same
 * way (m3-motion: "Easing & duration" for transitions). Physics-driven motion (flings, the back gesture's velocity)
 * keeps its own curves.
 */
object Motion {
    /** Begins and ends on screen. */
    val emphasized: Interpolator =
        PathInterpolator(
            Path().apply {
                moveTo(0f, 0f)
                cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
                cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
            },
        )

    /** Enters the screen. */
    val emphasizedDecelerate: Interpolator = PathInterpolator(0.05f, 0.7f, 0.1f, 1f)

    /** Leaves the screen for good. */
    val emphasizedAccelerate: Interpolator = PathInterpolator(0.3f, 0f, 0.8f, 0.15f)

    /** Small utility changes (fades of bars, selection). */
    val standard: Interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)

    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    const val SHORT2 = 100L
    const val SHORT3 = 150L
    const val SHORT4 = 200L
    const val MEDIUM2 = 300L
    const val MEDIUM4 = 400L

    private val preferences: PreferencesHelper by injectLazy()

    /** Settings → Appearance → Reduce motion: page changes are instant, slides and scales are skipped. */
    val reduced: Boolean get() = preferences.reduceMotion().get()

    /** False when the user turned animations off (system or app): slides and scales should become plain fades. */
    val enabled: Boolean get() = ValueAnimator.areAnimatorsEnabled() && !reduced
}
// 8SIX <--
