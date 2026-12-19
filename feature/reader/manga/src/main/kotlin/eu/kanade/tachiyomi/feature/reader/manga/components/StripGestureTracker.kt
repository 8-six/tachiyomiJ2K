package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import eu.kanade.tachiyomi.feature.reader.manga.state.StripZoomState
import kotlin.math.abs
import kotlin.math.sign

/**
 * One touch on the strip: a pinch zooms it, and one finger on a zoomed strip pans it sideways once it moves past
 * [slop], as J2K's zoom drag.
 */
internal class StripGestureTracker(
    private val zoom: StripZoomState,
    private val isPinchEnabled: Boolean,
    private val slop: Float,
) {
    var isPanning = false
        private set

    private val velocity = VelocityTracker()
    private var pending = 0f

    val velocityX: Float
        get() = velocity.calculateVelocity().x

    fun onEvent(event: PointerEvent) {
        val pressed = event.changes.count { change -> change.pressed }

        if (pressed > 1 && isPinchEnabled) {
            zoom.zoomBy(event.calculateZoom())
            // The strip must not scroll under a pinch.
            event.changes.forEach { change -> if (change.positionChanged()) change.consume() }
            isPanning = false
        } else if (pressed == 1 && zoom.isZoomedIn) {
            val change = event.changes.first { pointer -> pointer.pressed }

            velocity.addPosition(change.uptimeMillis, change.position)
            pan(event.calculatePan().x)
        }
    }

    private fun pan(dx: Float) {
        if (isPanning) {
            zoom.panBy(dx = dx, dy = 0f)
        } else {
            pending += dx
            isPanning = abs(pending) > slop

            if (isPanning) zoom.panBy(dx = pending - sign(pending) * slop, dy = 0f)
        }
    }
}
