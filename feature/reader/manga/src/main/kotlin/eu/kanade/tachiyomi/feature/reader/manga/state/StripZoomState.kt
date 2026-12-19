package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// J2K's WebtoonRecyclerView rates.
private const val ZOOM_OUT_SCALE = 0.5f
private const val MAX_SCALE = 3f
private const val DOUBLE_TAP_SCALE = 2f
private const val ZOOMED_IN_MARGIN = 0.01f

// J2K moves a zoomed fling by 0.4 * velocity / 2 pixels.
private const val FLING_DISTANCE_FACTOR = 0.2f

/**
 * J2K's long strip zoom: the whole strip scales around the screen center, from 1, or 0.5 with zoom out on, up to 3,
 * and pans sideways within the zoomed strip. Offsets are screen pixels. Scrolling the strip keeps the zoom.
 */
@Stable
class StripZoomState {
    var scale by mutableFloatStateOf(1f)
        private set
    var offsetX by mutableFloatStateOf(0f)
        private set
    var offsetY by mutableFloatStateOf(0f)
        private set

    /** `webtoon_enable_zoom_out`; turning it off while zoomed out is followed by [animateTo] the default zoom. */
    var isZoomOutEnabled = false

    /** Below 1 the strip is laid out taller by 1 / scale, so the scaled strip still fills the screen. */
    val layoutScale: Float by derivedStateOf { scale.coerceAtMost(1f) }

    val isZoomedIn: Boolean
        get() = scale > 1f + ZOOMED_IN_MARGIN

    private val minScale: Float
        get() = if (isZoomOutEnabled) ZOOM_OUT_SCALE else 1f

    private var width = 0f
    private var height = 0f
    private var animation: Job? = null

    /** The screen size the strip is drawn in, in pixels. */
    fun setViewport(
        width: Int,
        height: Int,
    ) {
        if (width.toFloat() == this.width && height.toFloat() == this.height) return

        this.width = width.toFloat()
        this.height = height.toFloat()
        panBy(dx = 0f, dy = 0f)
    }

    /** A pinch step around the screen center, as J2K's scale listener. */
    fun zoomBy(factor: Float) {
        scale = (scale * factor).coerceIn(minimumValue = minScale, maximumValue = MAX_SCALE)
        panBy(dx = 0f, dy = 0f)
    }

    /** Pans by [dx] and [dy] screen pixels inside the zoomed strip and returns how far it moved vertically. */
    fun panBy(
        dx: Float,
        dy: Float,
    ): Float {
        val before = offsetY

        offsetX = clamp(offset = offsetX + dx, length = width, scale = scale)
        offsetY = clamp(offset = offsetY + dy, length = height, scale = scale)

        return offsetY - before
    }

    /** Pans vertically only back toward the centered strip, never past it, and returns how far it moved. */
    fun panTowardCenter(dy: Float): Float {
        val limited =
            if (offsetY > 0f) {
                dy.coerceIn(minimumValue = -offsetY, maximumValue = 0f)
            } else {
                dy.coerceIn(minimumValue = 0f, maximumValue = -offsetY)
            }

        return panBy(dx = 0f, dy = limited)
    }

    /** J2K's double tap: back to the default zoom from any other, otherwise 2x toward the tapped point. */
    fun doubleTapTarget(
        x: Float,
        y: Float,
    ): StripZoomTarget =
        if (scale != 1f) {
            StripZoomTarget(scale = 1f, offsetX = 0f, offsetY = 0f)
        } else {
            val toCenterX = (width / 2f - x) * (DOUBLE_TAP_SCALE - 1f)
            val toCenterY = (height / 2f - y) * (DOUBLE_TAP_SCALE - 1f)

            StripZoomTarget(
                scale = DOUBLE_TAP_SCALE,
                offsetX = clamp(offset = toCenterX, length = width, scale = DOUBLE_TAP_SCALE),
                offsetY = clamp(offset = toCenterY, length = height, scale = DOUBLE_TAP_SCALE),
            )
        }

    /** Where a sideways fling of [velocityX] pixels per second ends, inside the zoomed strip. */
    fun flingTargetX(velocityX: Float): Float =
        clamp(offset = offsetX + velocityX * FLING_DISTANCE_FACTOR, length = width, scale = scale)

    /** Runs [block] in [scope] after cancelling the running zoom animation, so only one animation moves the strip. */
    fun launchAnimation(
        scope: CoroutineScope,
        block: suspend StripZoomState.() -> Unit,
    ) {
        animation?.cancel()
        animation = scope.launch { block() }
    }

    /** A finger on the strip stops a zoom animation, as J2K's touch takes over the recycler. */
    fun cancelAnimation() {
        animation?.cancel()
    }

    suspend fun animateTo(
        target: StripZoomTarget,
        spec: AnimationSpec<Float>,
    ) {
        val from = StripZoomTarget(scale = scale, offsetX = offsetX, offsetY = offsetY)

        animate(initialValue = 0f, targetValue = 1f, animationSpec = spec) { fraction, _ ->
            scale = lerp(start = from.scale, stop = target.scale, fraction = fraction)
            // A spring overshoots, so the pan stays inside the strip rather than showing the background past its edge.
            offsetX =
                clamp(
                    offset = lerp(start = from.offsetX, stop = target.offsetX, fraction = fraction),
                    length = width,
                    scale = scale,
                )
            offsetY =
                clamp(
                    offset = lerp(start = from.offsetY, stop = target.offsetY, fraction = fraction),
                    length = height,
                    scale = scale,
                )
        }
    }

    suspend fun animateOffsetX(
        target: Float,
        spec: AnimationSpec<Float>,
    ) {
        animate(initialValue = offsetX, targetValue = target, animationSpec = spec) { value, _ ->
            offsetX = clamp(offset = value, length = width, scale = scale)
        }
    }

    // Zoomed out, J2K keeps the strip centered: only a zoomed in strip has hidden parts to pan to.
    private fun clamp(
        offset: Float,
        length: Float,
        scale: Float,
    ): Float {
        val max = (length / 2f * (scale - 1f)).coerceAtLeast(0f)

        return offset.coerceIn(minimumValue = -max, maximumValue = max)
    }
}

private fun lerp(
    start: Float,
    stop: Float,
    fraction: Float,
): Float = start + (stop - start) * fraction
