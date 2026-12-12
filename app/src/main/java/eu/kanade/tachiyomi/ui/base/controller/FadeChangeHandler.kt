package eu.kanade.tachiyomi.ui.base.controller

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.View
import android.view.ViewGroup
import com.bluelinelabs.conductor.ControllerChangeHandler
import com.bluelinelabs.conductor.changehandler.AnimatorChangeHandler
import com.bluelinelabs.conductor.changehandler.FadeChangeHandler
import eu.kanade.tachiyomi.util.view.Motion

/**
 * A variation of the original [FadeChangeHandler] that will cross fade two views, but keep
 * the from view's alpha as 0
 */
class FadeChangeHandler : AnimatorChangeHandler {
    constructor() : super()
    constructor(removesFromViewOnPush: Boolean) : super(removesFromViewOnPush)
    constructor(duration: Long) : super(duration)
    constructor(duration: Long, removesFromViewOnPush: Boolean) : super(duration, removesFromViewOnPush)

    override fun getAnimator(
        container: ViewGroup,
        from: View?,
        to: View?,
        isPush: Boolean,
        toAddedToContainer: Boolean,
    ): Animator {
        val animator = AnimatorSet()
        if (to != null) {
            val start = if (toAddedToContainer) 0F else to.alpha
            animator.play(
                ObjectAnimator.ofFloat(to, View.ALPHA, start, 1f).apply {
                    // 8SIX: an opened page is opaque within the first frames (Material 3 emphasized decelerate)
                    // instead of after a slow-starting 300 ms fade
                    if (isPush) {
                        duration = Motion.SHORT3
                        interpolator = Motion.emphasizedDecelerate
                    }
                },
            )
        }
        if (from != null && (!isPush || removesFromViewOnPush)) {
            animator.play(ObjectAnimator.ofFloat(from, View.ALPHA, 0f))
        }
        return animator
    }

    override fun resetFromView(from: View) {}

    override fun copy(): ControllerChangeHandler =
        eu.kanade.tachiyomi.ui.base.controller
            .FadeChangeHandler(animationDuration, removesFromViewOnPush)
}
