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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

/** A row around a fold: the first child is [first] wide and [gap] stays empty before the next one. */
data class FoldSides(
    val first: Dp,
    val gap: Dp,
)

/** The sides of a row drawn inside a parent that already measured them, such as a page of a pager. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Saves threading it through every pager item.
val LocalFoldSides = compositionLocalOf<FoldSides?> { null }

@Composable
fun rememberFold(): TrackedFold {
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
            ?.let { area -> density.sidesOf(area = area, start = row.first) }

    return TrackedFold(sides = sides, modifier = modifier)
}

private fun Density.sidesOf(
    area: FoldArea,
    start: Int,
): FoldSides = FoldSides(first = (area.left - start).toDp(), gap = (area.right - area.left).toDp())
