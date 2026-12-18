package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * The big J2K tab title that scrolls away with the content under it, as the library, recents and
 * browse tabs show it above their floating search card. [topPadding] is the space above it, J2K's
 * toolbar row on the library.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiCollapsingTitle(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    topPadding: Dp = 24.dp,
) {
    val state = scrollBehavior.state

    Layout(
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = topPadding, bottom = 12.dp),
            )
        },
        modifier = modifier.clipToBounds(),
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val limit = -placeable.height.toFloat()

        if (state.heightOffsetLimit != limit) state.heightOffsetLimit = limit

        // Reading the offset here keeps scrolling to a relayout, with no recomposition.
        val height =
            (placeable.height + state.heightOffset)
                .roundToInt()
                .coerceIn(minimumValue = 0, maximumValue = placeable.height)

        layout(constraints.maxWidth, height) { placeable.place(x = 0, y = height - placeable.height) }
    }
}
