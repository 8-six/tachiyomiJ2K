package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.MotionScheme

/** How many times as fast the settings ask components to move, for a timed motion; the springs already follow it. */
val MotionScheme.speed: Float
    get() = (this as? ScaledMotionScheme)?.speed ?: 1f

/** [base] with its springs run [speed] times as fast: a spring's duration goes with one over its stiffness' root. */
internal class ScaledMotionScheme(
    private val base: MotionScheme,
    val speed: Float,
) : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = base.defaultSpatialSpec<T>().scaled()

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = base.fastSpatialSpec<T>().scaled()

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = base.slowSpatialSpec<T>().scaled()

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = base.defaultEffectsSpec<T>().scaled()

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = base.fastEffectsSpec<T>().scaled()

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = base.slowEffectsSpec<T>().scaled()

    private fun <T> FiniteAnimationSpec<T>.scaled(): FiniteAnimationSpec<T> =
        if (this is SpringSpec<T>) {
            spring(
                dampingRatio = dampingRatio,
                stiffness = stiffness * speed * speed,
                visibilityThreshold = visibilityThreshold,
            )
        } else {
            this
        }
}
