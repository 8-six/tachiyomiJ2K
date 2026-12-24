package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer

/**
 * The covers on screen that can move from one page to the other. A flight is only drawn: Compose's shared elements
 * need a `SharedTransitionLayout` around the pages, which measures all of them twice, at rest and in motion.
 */
@Stable
class CoverFlights {
    private val nodes = mutableStateListOf<CoverFlightNode>()
    private val outline = Path()

    /** True while [key]'s cover is on a page that comes in and on one that leaves. */
    internal fun isFlying(key: SharedCoverKey): Boolean =
        cover(key = key, isArriving = true) != null && cover(key = key, isArriving = false) != null

    internal fun add(node: CoverFlightNode) {
        nodes += node
    }

    internal fun remove(node: CoverFlightNode) {
        nodes -= node
    }

    private fun cover(
        key: SharedCoverKey,
        isArriving: Boolean,
    ): CoverFlightNode? =
        nodes.firstOrNull { node ->
            node.part.arrival != null && node.part.key == key && node.part.page.isArriving == isArriving
        }

    internal fun DrawScope.drawFlights() {
        val flying = nodes.filter { node -> isFlying(node.part.key) }

        flying
            .filter { node -> node.part.arrival != null && node.part.page.isArriving }
            .forEach { cover -> drawCover(cover) }

        flying
            .filter { node -> node.part.arrival == null }
            .forEach { over -> drawInPlace(over) }
    }

    // The cover of the page that comes in, from the place of the other one to its own. It fills its bounds on the
    // way and is cut to them, as a cover is on a page.
    private fun DrawScope.drawCover(cover: CoverFlightNode) {
        val start = cover(key = cover.part.key, isArriving = false)?.bounds()
        val end = cover.bounds()
        val layer = cover.layer

        if (start == null || end == null || layer == null) return

        val now = lerp(start = start, stop = end, fraction = (cover.part.arrival?.value ?: ARRIVED) / ARRIVED)
        val growth = maxOf(a = now.width / end.width, b = now.height / end.height)

        outline.rewind()
        outline.addOutline(
            cover.part.shape.createOutline(size = now.size, layoutDirection = layoutDirection, density = this),
        )

        translate(left = now.left, top = now.top) {
            clipPath(outline) {
                translate(left = (now.width - end.width) / 2f, top = (now.height - end.height) / 2f) {
                    scale(scale = growth, pivot = end.size.center) {
                        drawLayer(layer)
                    }
                }
            }
        }
    }

    private fun DrawScope.drawInPlace(over: CoverFlightNode) {
        val place = over.bounds() ?: return
        val layer = over.layer ?: return

        translate(left = place.left, top = place.top) { drawLayer(layer) }
    }
}

/** Goes around the pages: draws the flying covers over them. */
fun Modifier.drawsCoverFlights(flights: CoverFlights): Modifier =
    drawWithContent {
        drawContent()
        with(flights) { drawFlights() }
    }

/** The covers that move between the pages; null where none does. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once by the shell around its pages.
val LocalCoverFlights = staticCompositionLocalOf<CoverFlights?> { null }
