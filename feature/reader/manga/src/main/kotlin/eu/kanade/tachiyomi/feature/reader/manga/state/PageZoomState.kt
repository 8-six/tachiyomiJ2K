package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

private const val MAX_SCALE = 4f
private const val DOUBLE_TAP_SCALE = 2f

/** Pinch and double tap zoom of one paged item, panned within the zoomed page and reset by the next page. */
@Stable
class PageZoomState {
    var scale by mutableFloatStateOf(1f)
        private set
    var offsetX by mutableFloatStateOf(0f)
        private set
    var offsetY by mutableFloatStateOf(0f)
        private set

    val isZoomed: Boolean
        get() = scale > 1f

    /** Sets [target] as the page's initial zoom, or returns the page to fit-screen when there is none. */
    internal fun applyLandscapeZoom(target: LandscapeZoom?) {
        scale = target?.scale ?: 1f
        offsetX = target?.offsetX ?: 0f
        offsetY = target?.offsetY ?: 0f
    }

    /** Zooms by [factor] around the viewer's center and keeps the page covering the viewer. */
    fun zoomBy(
        factor: Float,
        width: Float,
        height: Float,
    ) {
        scale = (scale * factor).coerceIn(minimumValue = 1f, maximumValue = MAX_SCALE)
        panBy(dx = 0f, dy = 0f, width = width, height = height)
    }

    /** Pans by [dx] and [dy] and returns how far it moved horizontally, 0 once the page edge is reached. */
    fun panBy(
        dx: Float,
        dy: Float,
        width: Float,
        height: Float,
    ): Float {
        val maxX = width * (scale - 1f) / 2f
        val maxY = height * (scale - 1f) / 2f
        val before = offsetX

        offsetX = (offsetX + dx).coerceIn(minimumValue = -maxX, maximumValue = maxX)
        offsetY = (offsetY + dy).coerceIn(minimumValue = -maxY, maximumValue = maxY)

        return offsetX - before
    }

    /** The double tap of [toggle], eased over [durationMillis] (J2K's `pref_double_tap_anim_speed`). */
    suspend fun animateToggle(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        durationMillis: Int,
    ) {
        val fromScale = scale
        val fromX = offsetX
        val fromY = offsetY

        toggle(x = x, y = y, width = width, height = height)

        val toScale = scale
        val toX = offsetX
        val toY = offsetY

        if (durationMillis <= 0) return

        animate(initialValue = 0f, targetValue = 1f, animationSpec = tween(durationMillis)) { fraction, _ ->
            scale = fromScale + (toScale - fromScale) * fraction
            offsetX = fromX + (toX - fromX) * fraction
            offsetY = fromY + (toY - fromY) * fraction
        }
    }

    /** J2K's double tap: zoom in toward the tapped point, or back out when already zoomed. */
    fun toggle(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
    ) {
        if (isZoomed) {
            scale = 1f
            offsetX = 0f
            offsetY = 0f
        } else {
            scale = DOUBLE_TAP_SCALE
            panBy(
                dx = (width / 2f - x) * (DOUBLE_TAP_SCALE - 1f),
                dy = (height / 2f - y) * (DOUBLE_TAP_SCALE - 1f),
                width = width,
                height = height,
            )
        }
    }
}
