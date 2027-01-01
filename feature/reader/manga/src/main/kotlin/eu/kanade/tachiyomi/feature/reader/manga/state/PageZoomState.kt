package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.abs

private const val MAX_ZOOM = 4f
private const val DOUBLE_TAP_ZOOM = 2f

// J2K's image view zooms further in below this share of the double tap scale, and back out above it.
private const val DOUBLE_TAP_MARGIN = 0.9f

/** The zoom of one paged item, from the scale its [fit] opens with, panned no further than the page's own edges. */
@Stable
internal class PageZoomState(
    private val fit: PageFit,
) {
    private var zoom by mutableStateOf(fit.start)
    private val motion = MutatorMutex()

    /** Whether a finger has moved or zoomed this page, which keeps the landscape zoom from starting over it. */
    var isTouched = false
        private set

    val scale: Float
        get() = zoom.scale

    val offset: Offset
        get() = zoom.offset

    val viewerWidth: Float
        get() = fit.viewer.width

    /** Zooms by [factor], keeping the point under [focus] in place; the viewer's center when there is none. */
    fun zoomBy(
        factor: Float,
        focus: Offset? = null,
    ) {
        val minimum = fit.start.scale
        val scale = (zoom.scale * factor).coerceIn(minimumValue = minimum, maximumValue = minimum * MAX_ZOOM)

        isTouched = true
        zoom = zoomedTo(scale = scale, focus = focus)
    }

    /** Pans by [delta] and returns how far the page moved, which is less than that at its edges. */
    fun panBy(delta: Offset): Offset {
        val before = zoom.offset

        isTouched = true
        zoom = zoom.copy(offset = fit.insidePage(offset = before + delta, scale = zoom.scale))

        return zoom.offset - before
    }

    /** Whether the page still has hidden parts toward [delta], along the axis it mostly moves. */
    fun canPan(delta: Offset): Boolean {
        val isHorizontal = abs(delta.x) > abs(delta.y)
        val along = if (isHorizontal) Offset(x = delta.x, y = 0f) else Offset(x = 0f, y = delta.y)
        val target = fit.insidePage(offset = zoom.offset + along, scale = zoom.scale)

        // Less than a pixel left is the edge, as in J2K.
        return (target - zoom.offset).getDistance() >= 1f
    }

    /** J2K's double tap: in toward the point under [focus], or back out to the scale the page opened with. */
    fun doubleTapTarget(focus: Offset): PageZoom {
        val minimum = fit.start.scale
        val zoomedIn = minimum * DOUBLE_TAP_ZOOM

        return if (zoom.scale == minimum || zoom.scale <= zoomedIn * DOUBLE_TAP_MARGIN) {
            zoomedTo(scale = zoomedIn, focus = focus)
        } else {
            fit.start
        }
    }

    /** Stops the page where it is, for a finger that lands on it. A double tap's zoom still runs to its end. */
    suspend fun stop() {
        motion.mutate { }
    }

    suspend fun animateDoubleTap(
        focus: Offset,
        spec: AnimationSpec<Float>,
    ) {
        isTouched = true
        motion.mutate(MutatePriority.UserInput) { animateTo(target = doubleTapTarget(focus), spec = spec) }
    }

    /** J2K's `landscape_zoom`, unless the page was already moved; from [isFromEnd] it opens at its other side. */
    suspend fun animateLandscapeZoom(
        isFromEnd: Boolean,
        spec: AnimationSpec<Float>,
    ) {
        val target = fit.landscape ?: return
        val offset = if (isFromEnd) target.offset.copy(x = -target.offset.x) else target.offset

        if (!isTouched) motion.mutate { animateTo(target = target.copy(offset = offset), spec = spec) }
    }

    suspend fun animatePanBy(
        delta: Offset,
        spec: AnimationSpec<Float>,
    ) {
        isTouched = true
        motion.mutate {
            val offset = fit.insidePage(offset = zoom.offset + delta, scale = zoom.scale)

            animateTo(target = zoom.copy(offset = offset), spec = spec)
        }
    }

    suspend fun fling(
        velocity: Offset,
        spec: DecayAnimationSpec<Offset>,
    ) {
        motion.mutate {
            AnimationState(
                typeConverter = Offset.VectorConverter,
                initialValue = zoom.offset,
                initialVelocity = velocity,
            ).animateDecay(spec) {
                val delta = value - zoom.offset

                if (delta != Offset.Zero && panBy(delta) == Offset.Zero) cancelAnimation()
            }
        }
    }

    private suspend fun animateTo(
        target: PageZoom,
        spec: AnimationSpec<Float>,
    ) {
        val from = zoom

        animate(initialValue = 0f, targetValue = 1f, animationSpec = spec) { fraction, _ ->
            val scale = lerp(start = from.scale, stop = target.scale, fraction = fraction)

            val offset = lerp(start = from.offset, stop = target.offset, fraction = fraction)

            zoom = PageZoom(scale = scale, offset = fit.insidePage(offset = offset, scale = scale))
        }

        zoom = target
    }

    private fun zoomedTo(
        scale: Float,
        focus: Offset?,
    ): PageZoom {
        // Both are measured from the viewer's center, around which the page is scaled.
        val fromCenter = focus?.let { point -> point - fit.viewer.center } ?: Offset.Zero
        val offset = fromCenter - (fromCenter - zoom.offset) * (scale / zoom.scale)

        return PageZoom(scale = scale, offset = fit.insidePage(offset = offset, scale = scale))
    }
}
