package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.requireGraphicsContext

/** Draws its content in place, or into [layer] for [CoverFlights] to draw while the cover flies. */
internal class CoverFlightNode(
    var flights: CoverFlights,
    part: CoverFlightPart,
) : Modifier.Node(),
    DrawModifierNode,
    LayoutAwareModifierNode {
    var part by mutableStateOf(part)

    var layer: GraphicsLayer? = null
        private set

    private var coordinates: LayoutCoordinates? = null

    // Not on attach: a list composes tiles ahead that have no place yet, and none can be flown to.
    override fun onPlaced(coordinates: LayoutCoordinates) {
        if (this.coordinates == null) flights.add(this)
        this.coordinates = coordinates
    }

    override fun ContentDrawScope.draw() {
        if (!flights.isFlying(part.key)) {
            drawContent()

            return
        }

        val recorded = layer ?: requireGraphicsContext().createGraphicsLayer().also { layer = it }

        recordInto(recorded)
    }

    private fun ContentDrawScope.recordInto(recorded: GraphicsLayer) {
        val content = this

        recorded.record { content.drawContent() }
    }

    override fun onDetach() {
        flights.remove(this)
        coordinates = null
        layer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        layer = null
    }

    /** Where it lies on its page, or null while either is gone. */
    fun bounds(): Rect? {
        val page = part.page.coordinates?.takeIf { it.isAttached }
        val place = coordinates?.takeIf { it.isAttached }

        return if (page == null || place == null) {
            null
        } else {
            page.localBoundingBoxOf(sourceCoordinates = place, clipBounds = false)
        }
    }
}
