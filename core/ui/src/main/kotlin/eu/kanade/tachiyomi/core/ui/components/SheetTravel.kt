package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.layout
import kotlin.math.abs

private const val SHORT_WAY = 0.2f
private const val AT_REST_PX = 0.5f

/**
 * How a J2K sheet comes and goes: it fades over a fifth of the screen's height, where Material's sheet travels the
 * whole way. A finger on the sheet still moves it one to one. Plain fields: only the layer block uses them.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal class SheetTravel(
    private val state: SheetState,
) {
    private var hasArrived = false
    private var isAtRest = false
    private var isClosing = false
    private var restValue = SheetValue.Expanded

    /** How far the sheet of [height] is on its short way out of the [room], from 0 to 1, or 0 when on none. */
    fun progress(
        height: Int,
        room: Int,
    ): Float {
        val offset = state.requireOffset()
        val rest = rest(height = height, room = room)
        val isLeaving = state.targetValue == SheetValue.Hidden

        isClosing = isLeaving && (isClosing || isAtRest)
        isAtRest = abs(offset - rest) < AT_REST_PX
        hasArrived = hasArrived || isAtRest

        val isShortWay = !hasArrived || isClosing

        return if (isShortWay &&
            room > rest
        ) {
            ((offset - rest) / (room - rest)).coerceIn(minimumValue = 0f, maximumValue = 1f)
        } else {
            0f
        }
    }

    /** What to add to the sheet's own offset at [progress], so it covers the short way only. */
    fun shift(
        progress: Float,
        height: Int,
        room: Int,
    ): Float = progress * (SHORT_WAY * room - (room - rest(height = height, room = room)))

    private fun rest(
        height: Int,
        room: Int,
    ): Float {
        if (state.targetValue != SheetValue.Hidden) restValue = state.targetValue

        val expanded = (room - height).coerceAtLeast(0).toFloat()

        return if (restValue == SheetValue.PartiallyExpanded) maxOf(a = expanded, b = room / 2f) else expanded
    }
}

/** Goes on the sheet itself, over the offset Material gives it. */
internal fun Modifier.travels(travel: SheetTravel): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val room = constraints.maxHeight

        layout(width = placeable.width, height = placeable.height) {
            placeable.placeWithLayer(x = 0, y = 0) {
                val progress = travel.progress(height = placeable.height, room = room)

                // The sheet is drawn outside its layer's bounds, which an offscreen layer would cut it to.
                compositingStrategy = CompositingStrategy.ModulateAlpha
                alpha = 1f - progress
                translationY = travel.shift(progress = progress, height = placeable.height, room = room)
            }
        }
    }
