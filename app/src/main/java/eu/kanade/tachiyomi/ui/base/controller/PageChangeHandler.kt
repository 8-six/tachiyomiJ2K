package eu.kanade.tachiyomi.ui.base.controller

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import androidx.core.animation.doOnCancel
import androidx.core.animation.doOnEnd
import com.bluelinelabs.conductor.ControllerChangeHandler
import com.bluelinelabs.conductor.changehandler.AnimatorChangeHandler
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.view.Motion

// 8SIX -->

/**
 * Material 3 page motion (m3-motion, "Forward and backward" and "Top level"). The outgoing page fades out
 * fully before the incoming one fades in, so two pages never show on top of each other. [MainActivity] moves
 * the shared app bar with the same timing, so the whole page changes, not only the part below the app bar.
 */
sealed class PageChangeHandler(
    removesFromViewOnPush: Boolean,
) : AnimatorChangeHandler(DEFAULT_ANIMATION_DURATION, removesFromViewOnPush) {
    // DEFAULT_ANIMATION_DURATION: a set duration would override the shorter fades inside the page motion

    /**
     * Played together with the page motion, which starts only once the new page is laid out. [MainActivity] sets
     * it to move its app bar with the page.
     */
    var companion: Animator? = null

    protected fun Animator.withCompanion(): Animator {
        val other = companion ?: return this
        companion = null
        // Reduce motion: the app bar jumps to its end state with the page
        if (Motion.reduced) other.duration = 0
        return AnimatorSet().apply { playTogether(this@withCompanion, other) }
    }

    /** True after a predictive back gesture has already moved the pages. */
    protected fun isGestureFinish(
        from: View?,
        isPush: Boolean,
    ) = !isPush && from != null && from.translationX != 0f

    protected fun gestureFinish(
        from: View?,
        to: View?,
    ): Animator {
        val set = AnimatorSet()
        to?.let {
            set.play(ObjectAnimator.ofFloat(it, View.ALPHA, it.alpha, 1f))
            set.play(ObjectAnimator.ofFloat(it, View.TRANSLATION_X, it.translationX, 0f))
        }
        from?.let {
            set.play(ObjectAnimator.ofFloat(it, View.ALPHA, 0f))
            set.play(ObjectAnimator.ofFloat(it, View.TRANSLATION_X, it.translationX + slideDistance()))
        }
        set.duration = BACK_DURATION
        set.interpolator = DecelerateInterpolator(MainActivity.backVelocity.takeIf { it != 0f } ?: 1f)
        set.doOnEnd { to?.translationX = 0f }
        set.doOnCancel { to?.translationX = 0f }
        return set
    }

    /** Settings → Appearance → Reduce motion: the new page replaces the old one at once. */
    protected fun instant(
        from: View?,
        to: View?,
    ): Animator {
        val set = AnimatorSet()
        to?.let {
            it.translationX = 0f
            it.scaleX = 1f
            it.scaleY = 1f
            set.play(ObjectAnimator.ofFloat(it, View.ALPHA, 1f))
        }
        from?.let { set.play(ObjectAnimator.ofFloat(it, View.ALPHA, 0f)) }
        set.duration = 0
        return set
    }

    // Conductor calls this for the page left underneath after a push too, so its opacity stays as MainActivity
    // set it (hidden); a visible page underneath would show through the transparent pages above it
    override fun resetFromView(from: View) {
        from.translationX = 0f
        from.scaleX = 1f
        from.scaleY = 1f
    }

    companion object {
        const val DURATION = Motion.MEDIUM2

        /** The outgoing page is gone after this; the incoming one fades in for the rest of [DURATION]. */
        const val FADE_OUT = 90L

        /** Rest of the motion once a predictive back gesture is released. */
        const val BACK_DURATION = Motion.SHORT3

        fun slideDistance(): Float = if (Motion.enabled) 30.dpToPx.toFloat() else 0f

        /** Opacity of the outgoing page at [fraction] of [DURATION]. */
        fun outgoingAlpha(fraction: Float) = (1f - fraction * DURATION / FADE_OUT).coerceIn(0f, 1f)

        /** Opacity of the incoming page at [fraction] of [DURATION]. */
        fun incomingAlpha(fraction: Float) =
            Motion.standard.getInterpolation(
                ((fraction * DURATION - FADE_OUT) / (DURATION - FADE_OUT)).coerceIn(0f, 1f),
            )
    }
}

/**
 * Shared axis X for opening and closing a page: both pages travel 30dp along x in the same direction while
 * the content fades through.
 */
class SharedAxisChangeHandler : PageChangeHandler {
    constructor() : super(true)
    constructor(removesFromViewOnPush: Boolean) : super(removesFromViewOnPush)

    override fun getAnimator(
        container: ViewGroup,
        from: View?,
        to: View?,
        isPush: Boolean,
        toAddedToContainer: Boolean,
    ): Animator {
        if (isGestureFinish(from, isPush)) return gestureFinish(from, to).withCompanion()
        if (Motion.reduced) return instant(from, to).withCompanion()
        val direction = if (isPush) 1f else -1f
        val set = AnimatorSet()
        from?.let {
            set.play(
                ObjectAnimator.ofFloat(it, View.ALPHA, 0f).apply {
                    duration = FADE_OUT
                    interpolator = Motion.standard
                },
            )
            set.play(
                ObjectAnimator.ofFloat(it, View.TRANSLATION_X, 0f, -direction * slideDistance()).apply {
                    duration = DURATION
                    interpolator = Motion.emphasizedDecelerate
                },
            )
        }
        to?.let {
            it.alpha = 0f
            set.play(
                ObjectAnimator.ofFloat(it, View.ALPHA, 0f, 1f).apply {
                    startDelay = FADE_OUT
                    duration = DURATION - FADE_OUT
                    interpolator = Motion.standard
                },
            )
            set.play(
                ObjectAnimator.ofFloat(it, View.TRANSLATION_X, direction * slideDistance(), 0f).apply {
                    duration = DURATION
                    interpolator = Motion.emphasizedDecelerate
                },
            )
        }
        set.doOnEnd { to?.translationX = 0f }
        set.doOnCancel {
            to?.alpha = 1f
            to?.translationX = 0f
        }
        return set.withCompanion()
    }

    override fun copy(): ControllerChangeHandler = SharedAxisChangeHandler(removesFromViewOnPush)
}

/** Fade through for switching top-level destinations: out, then in with a slight grow (0.92 to 1). */
class FadeThroughChangeHandler : PageChangeHandler {
    constructor() : super(true)
    constructor(removesFromViewOnPush: Boolean) : super(removesFromViewOnPush)

    override fun getAnimator(
        container: ViewGroup,
        from: View?,
        to: View?,
        isPush: Boolean,
        toAddedToContainer: Boolean,
    ): Animator {
        if (isGestureFinish(from, isPush)) return gestureFinish(from, to).withCompanion()
        if (Motion.reduced) return instant(from, to).withCompanion()
        val set = AnimatorSet()
        from?.let {
            set.play(
                ObjectAnimator.ofFloat(it, View.ALPHA, 0f).apply {
                    duration = FADE_OUT
                    interpolator = Motion.standard
                },
            )
        }
        to?.let {
            it.alpha = 0f
            set.play(
                ObjectAnimator.ofFloat(it, View.ALPHA, 0f, 1f).apply {
                    startDelay = FADE_OUT
                    duration = DURATION - FADE_OUT
                    interpolator = Motion.standard
                },
            )
            if (Motion.enabled) {
                listOf(View.SCALE_X, View.SCALE_Y).forEach { property ->
                    set.play(
                        ObjectAnimator.ofFloat(it, property, SCALE, 1f).apply {
                            startDelay = FADE_OUT
                            duration = DURATION - FADE_OUT
                            interpolator = Motion.emphasizedDecelerate
                        },
                    )
                }
                it.scaleX = SCALE
                it.scaleY = SCALE
            }
        }
        val reset = {
            to?.alpha = 1f
            to?.scaleX = 1f
            to?.scaleY = 1f
        }
        set.doOnEnd { reset() }
        set.doOnCancel { reset() }
        return set.withCompanion()
    }

    override fun copy(): ControllerChangeHandler = FadeThroughChangeHandler(removesFromViewOnPush)

    private companion object {
        const val SCALE = 0.92f
    }
}
// 8SIX <--
