package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * J2K's search-only bar for the small toolbar setting: the whole bar follows the scroll, out of view
 * on the way down and back on the way up, as [scrollBehavior] (an enter-always one) moves it. [isPinned] brings it
 * whole into view and holds it there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryScrollAwayBar(
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    isPinned: Boolean = false,
    content: @Composable () -> Unit,
) {
    val state = scrollBehavior.state

    Layout(content = content, modifier = modifier.clipToBounds()) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val limit = -placeable.height.toFloat()

        if (state.heightOffsetLimit != limit) state.heightOffsetLimit = limit

        // Reading the offset here keeps scrolling to a relayout, with no recomposition.
        val height =
            if (isPinned) {
                placeable.height
            } else {
                (placeable.height + state.heightOffset)
                    .roundToInt()
                    .coerceIn(minimumValue = 0, maximumValue = placeable.height)
            }

        layout(constraints.maxWidth, height) { placeable.place(x = 0, y = height - placeable.height) }
    }
}
