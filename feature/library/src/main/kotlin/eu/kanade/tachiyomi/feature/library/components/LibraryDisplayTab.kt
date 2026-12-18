package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import kotlin.math.roundToInt

// J2K's grid size slider has eight steps, 0 to 7, and step 3 is the default size of 1.
private const val GRID_STEPS = 7
private const val GRID_STEP_DEFAULT = 3f
private const val GRID_STEP_SCALE = 2f
private const val GRID_STEP_OFFSET = 0.5f

internal fun gridSizeToStep(gridSize: Float): Float =
    ((gridSize + GRID_STEP_OFFSET) * GRID_STEP_SCALE)
        .roundToInt()
        .coerceIn(minimumValue = 0, maximumValue = GRID_STEPS)
        .toFloat()

internal fun gridStepToSize(step: Float): Float = step / GRID_STEP_SCALE - GRID_STEP_OFFSET

/** The J2K `Display` tab: layout, grid size and the cover options. */
@Composable
internal fun LibraryDisplayTab(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layouts = LibraryLayout.entries

    Column(modifier = modifier.fillMaxWidth()) {
        LibrarySheetChoice(
            options = layouts.map { layout -> stringResource(layout.labelRes()) },
            selected = layouts.indexOf(display.layout),
            onSelect = { index -> onDisplayChange(display.copy(layout = layouts[index])) },
        )

        GridSizeRow(
            gridSize = display.gridSize,
            onGridSizeChange = { size -> onDisplayChange(display.copy(gridSize = size)) },
        )

        LibrarySettingsGroup(items = displaySwitches(display = display, onDisplayChange = onDisplayChange))
    }
}

@Composable
private fun displaySwitches(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
): List<SheetItem> {
    val staggeredNote = stringResource(R.string.library_display_staggered_needs_non_uniform)

    val compactAuthors =
        SheetItem.Switch(
            label = stringResource(R.string.library_display_compact_authors),
            isChecked = display.isCompactGridAuthors,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCompactGridAuthors = isOn)) },
        )

    return listOfNotNull(
        SheetItem.Switch(
            label = stringResource(R.string.library_display_uniform_covers),
            isChecked = display.isUniformGrid,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isUniformGrid = isOn)) },
        ),
        // J2K keeps the staggered grid visible but off while covers are uniform, and says why.
        SheetItem.Switch(
            label = stringResource(R.string.library_display_staggered_grid),
            isChecked = display.isStaggeredGrid,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isStaggeredGrid = isOn)) },
            subtitle = staggeredNote.takeIf { display.isUniformGrid },
            isEnabled = !display.isUniformGrid,
        ),
        SheetItem.Switch(
            label = stringResource(R.string.library_display_cover_outline),
            isChecked = display.isOutlineOnCovers,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isOutlineOnCovers = isOn)) },
        ),
        compactAuthors.takeIf { display.layout == LibraryLayout.COMPACT_GRID },
    )
}

@Composable
private fun GridSizeRow(
    gridSize: Float,
    onGridSizeChange: (Float) -> Unit,
) {
    // The slider moves freely and the grid only changes when the finger lifts, as in J2K.
    val slider =
        remember(gridSize) {
            SliderState(gridSizeToStep(gridSize), GRID_STEPS - 1, 0f..GRID_STEPS.toFloat())
        }

    val step = slider.value
    val density = LocalDensity.current
    val widthDp =
        with(density) {
            LocalWindowInfo.current.containerSize.width
                .toDp()
                .value
        }

    val columns = libraryGridColumns(widthDp = widthDp, gridSize = gridStepToSize(step))

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = DisplaySheetEdge)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.library_display_grid_size),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = pluralStringResource(id = R.plurals.library_display_per_row, count = columns, columns),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TextButton(
                onClick = { onGridSizeChange(gridStepToSize(GRID_STEP_DEFAULT)) },
                enabled = step != GRID_STEP_DEFAULT,
            ) {
                Text(stringResource(R.string.library_display_reset))
            }
        }

        Slider(
            state = slider,
            onValueChange = { value -> slider.value = value },
            onValueChangeFinished = { onGridSizeChange(gridStepToSize(slider.value)) },
        )
    }
}

private fun LibraryLayout.labelRes(): Int =
    when (this) {
        LibraryLayout.LIST -> R.string.library_display_list
        LibraryLayout.COMPACT_GRID -> R.string.library_display_compact_grid
        LibraryLayout.COMFORTABLE_GRID -> R.string.library_display_comfortable_grid
        LibraryLayout.COVER_ONLY_GRID -> R.string.library_display_cover_only_grid
    }
