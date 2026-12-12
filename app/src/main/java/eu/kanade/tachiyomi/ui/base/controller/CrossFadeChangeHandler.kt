package eu.kanade.tachiyomi.ui.base.controller

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.PathInterpolator
import androidx.core.animation.doOnCancel
import androidx.core.animation.doOnEnd
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator
import com.bluelinelabs.conductor.ControllerChangeHandler
import com.bluelinelabs.conductor.changehandler.AnimatorChangeHandler
import eu.kanade.tachiyomi.ui.main.MainActivity
import kotlin.math.roundToLong

class CrossFadeChangeHandler : AnimatorChangeHandler {
    constructor() : super()
    constructor(removesFromViewOnPush: Boolean) : super(removesFromViewOnPush)
    constructor(duration: Long) : super(duration)
    constructor(duration: Long, removesFromViewOnPush: Boolean) : super(
        duration,
        removesFromViewOnPush,
    )

    override fun getAnimator(
        container: ViewGroup,
        from: View?,
        to: View?,
        isPush: Boolean,
        toAddedToContainer: Boolean,
    ): Animator {
        // 8SIX -->
        // Opening a page follows Material 3's forward motion: the new page slides in a tenth of the width and is
        // opaque within the first frames (emphasized decelerate), while the old one fades out quickly, so a tap shows
        // the page at once instead of after a slow-starting 200 ms cross-fade
        if (isPush) return pushAnimator(from, to, toAddedToContainer)
        // 8SIX <--
        val animatorSet = AnimatorSet()
        if (to != null) {
            val start = if (toAddedToContainer) 0F else to.alpha
            animatorSet.play(ObjectAnimator.ofFloat(to, View.ALPHA, start, 1f))
        }
        if (from != null) {
            animatorSet.play(ObjectAnimator.ofFloat(from, View.ALPHA, 0f))
        }
        if (isPush) {
            if (from != null) {
                animatorSet.play(
                    ObjectAnimator.ofFloat(
                        from,
                        View.TRANSLATION_X,
                        -from.width.toFloat() * 0.2f,
                    ),
                )
            }
            if (to != null) {
                animatorSet.play(
                    ObjectAnimator.ofFloat(
                        to,
                        View.TRANSLATION_X,
                        to.width.toFloat() * 0.2f,
                        0f,
                    ),
                )
            }
        } else {
            if (from != null) {
                animatorSet.play(
                    ObjectAnimator.ofFloat(
                        from,
                        View.TRANSLATION_X,
                        from.width.toFloat() * 0.2f,
                    ),
                )
            }
            if (to != null) {
                // Allow this to have a nice transition when coming off an aborted push animation or
                // from back gesture
                val fromLeft = from?.translationX ?: 0f
                animatorSet.play(
                    ObjectAnimator.ofFloat(
                        to,
                        View.TRANSLATION_X,
                        fromLeft - to.width * 0.2f,
                        0f,
                    ),
                )
            }
        }
        animatorSet.duration =
            if (isPush) {
                200
            } else {
                from
                    ?.let {
                        val startX = from.width.toFloat() * 0.2f
                        (((startX - it.x) / startX) * 150f).takeIf(Float::isFinite)
                    }?.roundToLong() ?: 150
            }
        animatorSet.doOnCancel { to?.x = 0f }
        animatorSet.doOnEnd { to?.x = 0f }
        if (!isPush &&
            from?.x != null &&
            from.x != 0f &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            animatorSet.interpolator =
                if (MainActivity.backVelocity != 0f) {
                    DecelerateInterpolator(MainActivity.backVelocity)
                } else {
                    LinearOutSlowInInterpolator()
                }
        }
        return animatorSet
    }

    // 8SIX -->
    private fun pushAnimator(
        from: View?,
        to: View?,
        toAddedToContainer: Boolean,
    ): Animator {
        val reduceMotion = !ValueAnimator.areAnimatorsEnabled()
        val animatorSet = AnimatorSet()
        if (to != null) {
            val start = if (toAddedToContainer) 0F else to.alpha
            animatorSet.play(
                ObjectAnimator.ofFloat(to, View.ALPHA, start, 1f).apply {
                    duration = 150
                    interpolator = EMPHASIZED_DECELERATE
                },
            )
            if (!reduceMotion) {
                animatorSet.play(
                    ObjectAnimator.ofFloat(to, View.TRANSLATION_X, to.width * 0.1f, 0f).apply {
                        duration = 300
                        interpolator = EMPHASIZED_DECELERATE
                    },
                )
            }
        }
        if (from != null) {
            animatorSet.play(
                ObjectAnimator.ofFloat(from, View.ALPHA, 0f).apply {
                    duration = 100
                    interpolator = EMPHASIZED_ACCELERATE
                },
            )
            if (!reduceMotion) {
                animatorSet.play(
                    ObjectAnimator.ofFloat(from, View.TRANSLATION_X, -from.width * 0.1f).apply {
                        duration = 300
                        interpolator = EMPHASIZED_DECELERATE
                    },
                )
            }
        }
        animatorSet.doOnCancel { to?.x = 0f }
        animatorSet.doOnEnd { to?.x = 0f }
        return animatorSet
    }

    private companion object {
        val EMPHASIZED_DECELERATE = PathInterpolator(0.05f, 0.7f, 0.1f, 1f)
        val EMPHASIZED_ACCELERATE = PathInterpolator(0.3f, 0f, 0.8f, 0.15f)
    }
    // 8SIX <--

    override fun resetFromView(from: View) {
        from.translationX = 0f
    }

    override fun copy(): ControllerChangeHandler = CrossFadeChangeHandler(animationDuration, removesFromViewOnPush)
}
