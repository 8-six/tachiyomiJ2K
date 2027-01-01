package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.Velocity
import eu.kanade.tachiyomi.feature.reader.manga.state.PageZoomState

/**
 * One touch on a paged item. As in J2K, it is settled once, past [slop], whether the touch pans the page or belongs to
 * the pager: a pan that reaches the page's edge does not go on to turn the page.
 */
internal class PageGestureTracker(
    private val zoom: PageZoomState,
    private val slop: Float,
    private val onPinch: () -> Unit,
) {
    private enum class Owner { UNDECIDED, PAGE, PAGER }

    private val tracker = VelocityTracker()
    private var owner = Owner.UNDECIDED
    private var pending = Offset.Zero
    private var hasPinched = false

    /** The speed the finger left a panned page with; null when the page was not being panned. */
    val flingVelocity: Offset?
        get() = tracker.calculateVelocity().takeIf { owner == Owner.PAGE && !hasPinched }?.toOffset()

    fun onEvent(event: PointerEvent) {
        val isPinch = event.changes.count { change -> change.pressed } > 1

        if (isPinch && owner != Owner.PAGER) {
            pinch(event)
        } else if (owner != Owner.PAGER) {
            drag(event)
        }

        if (owner == Owner.PAGE) {
            event.changes.filter { change -> change.positionChanged() }.forEach { change -> change.consume() }
        }
    }

    private fun pinch(event: PointerEvent) {
        val centroid = event.calculateCentroid()

        if (!hasPinched) onPinch()

        owner = Owner.PAGE
        hasPinched = true
        zoom.zoomBy(factor = event.calculateZoom(), focus = centroid.takeIf { point -> point.isSpecified })
        zoom.panBy(event.calculatePan())
    }

    private fun drag(event: PointerEvent) {
        val pan = event.calculatePan()

        event.changes.firstOrNull()?.let(tracker::addPointerInputChange)

        if (owner == Owner.PAGE) {
            zoom.panBy(pan)
        } else {
            pending += pan

            if (pending.getDistance() > slop) {
                owner = if (zoom.canPan(pending)) Owner.PAGE else Owner.PAGER
            }
        }
    }
}

private fun Velocity.toOffset(): Offset = Offset(x = x, y = y)
