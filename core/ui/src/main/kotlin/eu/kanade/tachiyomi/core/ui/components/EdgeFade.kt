package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val FadeWidth = 24.dp

/** Fades a row that scrolls sideways with [scroll] at each edge with more behind it, instead of cutting it there. */
fun Modifier.fadesAtEdges(scroll: ScrollState): Modifier =
    fadesAtEdges(scroll = scroll, isLonger = { scroll.maxValue > 0 })

/** [fadesAtEdges] for a lazy row. */
fun Modifier.fadesAtEdges(row: LazyListState): Modifier =
    fadesAtEdges(scroll = row, isLonger = { row.canScrollForward || row.canScrollBackward })

private fun Modifier.fadesAtEdges(
    scroll: ScrollableState,
    isLonger: () -> Boolean,
): Modifier =
    graphicsLayer {
        // The fade erases the row alone, not the page behind it; a row that fits needs no layer of its own.
        compositingStrategy = if (isLonger()) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }.drawWithContent {
        drawContent()

        val isRightToLeft = layoutDirection == LayoutDirection.Rtl

        if (if (isRightToLeft) scroll.canScrollForward else scroll.canScrollBackward) eraseEdge(edge = 0f, inward = 1f)

        if (if (isRightToLeft) scroll.canScrollBackward else scroll.canScrollForward) {
            eraseEdge(edge = size.width, inward = -1f)
        }
    }

private fun ContentDrawScope.eraseEdge(
    edge: Float,
    inward: Float,
) {
    val width = FadeWidth.toPx()
    val inner = edge + inward * width

    drawRect(
        brush = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = edge, endX = inner),
        topLeft = Offset(x = minOf(a = edge, b = inner), y = 0f),
        size = Size(width = width, height = size.height),
        blendMode = BlendMode.DstOut,
    )
}
