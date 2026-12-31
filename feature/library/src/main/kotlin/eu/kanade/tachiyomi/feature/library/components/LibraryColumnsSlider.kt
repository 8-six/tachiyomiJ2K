package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiSlider
import eu.kanade.tachiyomi.feature.library.R
import kotlin.math.roundToInt

// J2K's grid size slider has eight steps, 0 to 7, and step 3 is the default size of 1.
private const val GRID_STEPS = 7
private const val GRID_STEP_SCALE = 2f
private const val GRID_STEP_OFFSET = 0.5f

internal fun gridSizeToStep(gridSize: Float): Float =
    ((gridSize + GRID_STEP_OFFSET) * GRID_STEP_SCALE)
        .roundToInt()
        .coerceIn(minimumValue = 0, maximumValue = GRID_STEPS)
        .toFloat()

internal fun gridStepToSize(step: Float): Float = step / GRID_STEP_SCALE - GRID_STEP_OFFSET

/** How large the covers of the grid are, told by how many fit in a row of [gridWidthPx]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryColumnsSlider(
    gridSize: Float,
    gridWidthPx: Int,
    onGridSizeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Turned around, so the covers get smaller and more as it goes to the end. The grid only changes when the finger
    // lifts.
    val slider =
        remember(gridSize) {
            SliderState(GRID_STEPS - gridSizeToStep(gridSize), GRID_STEPS - 1, 0f..GRID_STEPS.toFloat())
        }

    val columns = columnsAt(gridSize = gridStepToSize(GRID_STEPS - slider.value), gridWidthPx = gridWidthPx)

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = TachiTokens.ListHorizontalMargin)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.library_columns),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = columns.toString(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        TachiSlider(
            state = slider,
            onValueChange = { value -> slider.value = value },
            onValueChangeFinished = { onGridSizeChange(gridStepToSize(GRID_STEPS - slider.value)) },
        )
    }
}

// The columns the grid has now, counted from its own width; without a grid on screen, from the window's.
@Composable
private fun columnsAt(
    gridSize: Float,
    gridWidthPx: Int,
): Int {
    val widthPx = gridWidthPx.takeIf { width -> width > 0 } ?: LocalWindowInfo.current.containerSize.width
    val widthDp = with(LocalDensity.current) { widthPx.toDp() }

    return libraryGridColumns(widthDp = widthDp.value, gridSize = gridSize)
}
