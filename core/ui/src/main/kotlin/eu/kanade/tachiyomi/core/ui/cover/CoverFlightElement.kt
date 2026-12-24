package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo

internal data class CoverFlightElement(
    val flights: CoverFlights,
    val part: CoverFlightPart,
) : ModifierNodeElement<CoverFlightNode>() {
    override fun create(): CoverFlightNode = CoverFlightNode(flights = flights, part = part)

    override fun update(node: CoverFlightNode) {
        node.flights = flights
        node.part = part
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "coverFlight"
        properties["part"] = part
    }
}
