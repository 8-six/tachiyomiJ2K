package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/** A row around a fold: the first child, at the row's starting edge, is [first] wide and [gap] stays empty after it. */
data class FoldSides(
    val first: Dp,
    val gap: Dp,
)

/** The sides of a row drawn inside a parent that already measured them, such as a page of a pager. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Saves threading it through every pager item.
val LocalFoldSides = compositionLocalOf<FoldSides?> { null }

/** [direction] is the row's own: its first child is on the right of a right to left row. */
@Composable
fun rememberFold(direction: LayoutDirection = LocalLayoutDirection.current): TrackedFold {
    val fold = LocalFoldArea.current
    val density = LocalDensity.current
    var row by remember { mutableStateOf(IntRange.EMPTY) }
    val modifier =
        remember {
            Modifier.onGloballyPositioned { coordinates ->
                val start = coordinates.positionInWindow().x.roundToInt()

                row = start until start + coordinates.size.width
            }
        }

    val sides =
        fold
            ?.takeIf { area -> area.left > row.first && area.right < row.last }
            ?.let { area -> density.sidesOf(area = area, row = row, direction = direction) }

    return TrackedFold(sides = sides, modifier = modifier)
}

private fun Density.sidesOf(
    area: FoldArea,
    row: IntRange,
    direction: LayoutDirection,
): FoldSides {
    val first =
        when (direction) {
            LayoutDirection.Ltr -> area.left - row.first
            LayoutDirection.Rtl -> row.last + 1 - area.right
        }

    return FoldSides(first = first.toDp(), gap = (area.right - area.left).toDp())
}
