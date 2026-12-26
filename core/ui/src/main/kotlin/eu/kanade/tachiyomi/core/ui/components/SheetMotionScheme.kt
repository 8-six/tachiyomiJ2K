package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.MotionScheme
import eu.kanade.tachiyomi.core.designsystem.theme.speed
import kotlin.math.roundToInt

private const val SHOW_MILLIS = 400
private const val HIDE_MILLIS = 350

private const val TURN_AT = 1f / 6f
private const val TURN_VALUE = 0.4f

private val Setting = CubicBezierEasing(a = 0.3f, b = 0f, c = 0.8f, d = 0.15f)
private val Arriving = CubicBezierEasing(a = 0.05f, b = 0.7f, c = 0.1f, d = 1f)

// The Material Components' `m3_sys_motion_easing_emphasized`: a path of two curves that meet at the turn.
private val Emphasized =
    Easing { fraction ->
        if (fraction < TURN_AT) {
            TURN_VALUE * Setting.transform(fraction / TURN_AT)
        } else {
            TURN_VALUE + (1f - TURN_VALUE) * Arriving.transform((fraction - TURN_AT) / (1f - TURN_AT))
        }
    }

/** The times of J2K's sheets, in the specs Material's sheet reads to show, to settle and to hide. */
internal class SheetMotionScheme(
    private val base: MotionScheme,
) : MotionScheme by base {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = emphasized(SHOW_MILLIS)

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = emphasized(HIDE_MILLIS)

    private fun <T> emphasized(millis: Int): FiniteAnimationSpec<T> =
        tween(durationMillis = (millis / base.speed).roundToInt(), easing = Emphasized)
}
