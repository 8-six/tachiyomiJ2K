package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsGroup
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsItem
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsSection
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.layoutFor
import kotlin.math.roundToInt

// J2K's grid size slider has eight steps, 0 to 7, and step 3 is the default size of 1.
private const val GRID_STEPS = 7
private const val GRID_STEP_DEFAULT = 3f
private const val GRID_STEP_SCALE = 2f
private const val GRID_STEP_OFFSET = 0.5f
private val TallScreen = 720.dp
private val Toolbar = 72.dp

internal fun gridSizeToStep(gridSize: Float): Float =
    ((gridSize + GRID_STEP_OFFSET) * GRID_STEP_SCALE)
        .roundToInt()
        .coerceIn(minimumValue = 0, maximumValue = GRID_STEPS)
        .toFloat()

internal fun gridStepToSize(step: Float): Float = step / GRID_STEP_SCALE - GRID_STEP_OFFSET

/** The J2K `Display` tab: layout, grid size and the cover options. */
@Suppress("UnstableCollections") // The sections come from the screen state and change with it.
@Composable
internal fun LibraryDisplayTab(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    modifier: Modifier = Modifier,
    sections: List<LibrarySection> = emptyList(),
) {
    Column(modifier = modifier.fillMaxWidth()) {
        TachiSettingsSection(title = stringResource(R.string.library_display_tab))

        LayoutChoice(display = display, sections = sections, onDisplayChange = onDisplayChange)

        GridSizeRow(
            gridSize = display.gridSize,
            onGridSizeChange = { size -> onDisplayChange(display.copy(gridSize = size)) },
        )

        TachiSettingsGroup(items = displaySwitches(display = display, onDisplayChange = onDisplayChange))
    }
}

// The shared layout, or with "per category" on the layout of the category picked above the previews.
@Suppress("UnstableCollections") // The sections come from the screen state and change with it.
@Composable
private fun LayoutChoice(
    display: LibraryDisplaySettings,
    sections: List<LibrarySection>,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
) {
    val isPerCategoryOffered = sections.size > 1
    val isPerCategory = display.isLayoutPerCategory && isPerCategoryOffered
    var targetIndex by rememberSaveable { mutableIntStateOf(0) }
    val target = sections.getOrNull(targetIndex.coerceAtMost(sections.lastIndex))

    if (isPerCategoryOffered) {
        PerCategorySwitch(
            isChecked = display.isLayoutPerCategory,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isLayoutPerCategory = isOn)) },
        )
    }

    val targetId = target?.sectionId()

    if (isPerCategory && targetId != null) {
        // Compact: the category to edit in a menu, then its four layouts as one button group.
        TachiSettingsGroup(
            items =
                listOf(
                    layoutTargetMenu(sections = sections, selected = targetIndex) { index -> targetIndex = index },
                ),
        )

        val layouts = LibraryLayout.entries

        TachiChoiceButtons(
            options = layouts.map { layout -> stringResource(layout.labelRes()) },
            selected = layouts.indexOf(display.layoutFor(targetId)),
            onSelect = { index ->
                onDisplayChange(display.copy(categoryLayouts = display.categoryLayouts + (targetId to layouts[index])))
            },
        )
    } else {
        LibraryLayoutPicker(
            selected = display.layout,
            onSelect = { layout -> onDisplayChange(display.copy(layout = layout)) },
        )
    }
}

// A plain row on the sheet's own surface, set apart from the layout previews below it.
@Composable
private fun PerCategorySwitch(
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = isChecked, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(horizontal = DisplaySheetEdge + 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.library_display_layout_per_category),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.library_display_layout_per_category_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Switch(checked = isChecked, onCheckedChange = null)
    }
}

@Composable
private fun displaySwitches(
    display: LibraryDisplaySettings,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
): List<TachiSettingsItem> {
    // J2K marks the staggered grid as beta, and while it is off says why instead.
    val staggeredNote =
        stringResource(
            if (display.isUniformGrid) {
                R.string.library_display_staggered_needs_non_uniform
            } else {
                R.string.library_display_beta
            },
        )

    val compactAuthors =
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_display_compact_authors),
            isChecked = display.isCompactGridAuthors,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isCompactGridAuthors = isOn)) },
        )

    return listOfNotNull(
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_display_uniform_covers),
            isChecked = display.isUniformGrid,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isUniformGrid = isOn)) },
        ),
        // J2K keeps the staggered grid visible but off while covers are uniform, and says why.
        TachiSettingsItem.Switch(
            label = stringResource(R.string.library_display_staggered_grid),
            isChecked = display.isStaggeredGrid,
            onCheckedChange = { isOn -> onDisplayChange(display.copy(isStaggeredGrid = isOn)) },
            subtitle = staggeredNote,
            isEnabled = !display.isUniformGrid,
        ),
        TachiSettingsItem.Switch(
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
    val touches = remember { MutableInteractionSource() }
    val isPressed by touches.collectIsPressedAsState()
    val isDragged by touches.collectIsDraggedAsState()

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = DisplaySheetEdge)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.library_display_grid_size),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = gridSizeSummary(gridSize = gridStepToSize(step), isSliding = isPressed || isDragged),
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
            interactionSource = touches,
        )
    }
}

// J2K shows the columns of this orientation, and while the slider moves those of the other one too.
@Composable
private fun gridSizeSummary(
    gridSize: Float,
    isSliding: Boolean,
): String {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize
    val (widthDp, heightDp) = with(density) { window.width.toDp() to window.height.toDp() }
    val columns = libraryGridColumns(widthDp = widthDp.value, gridSize = gridSize)

    if (!isSliding) {
        return pluralStringResource(id = R.plurals.library_display_per_row, count = columns, columns)
    }

    // J2K measures the turned screen by its height, less the toolbar on tall screens and the cutouts.
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val toolbar = if (heightDp >= TallScreen) Toolbar else 0.dp
    val turnedDp = heightDp - toolbar - cutout.calculateTopPadding() - cutout.calculateBottomPadding()
    val portrait = stringResource(R.string.library_display_portrait)
    val landscape = stringResource(R.string.library_display_landscape)
    val isLandscape = widthDp > heightDp

    return stringResource(
        R.string.library_display_both_orientations,
        if (isLandscape) landscape else portrait,
        columns,
        if (isLandscape) portrait else landscape,
        libraryGridColumns(widthDp = turnedDp.value, gridSize = gridSize),
    )
}

internal fun LibraryLayout.labelRes(): Int =
    when (this) {
        LibraryLayout.LIST -> R.string.library_display_list
        LibraryLayout.COMPACT_GRID -> R.string.library_display_compact_grid
        LibraryLayout.COMFORTABLE_GRID -> R.string.library_display_comfortable_grid
        LibraryLayout.COVER_ONLY_GRID -> R.string.library_display_cover_only_grid
    }

@Suppress("UnstableCollections") // The sections come from the screen state and change with it.
@Composable
private fun layoutTargetMenu(
    sections: List<LibrarySection>,
    selected: Int,
    onSelect: (Int) -> Unit,
): TachiSettingsItem.Menu =
    TachiSettingsItem.Menu(
        label = stringResource(R.string.library_display_layout_for),
        options = sections.map { section -> librarySectionHeaderTitle(section.key, section.title) },
        selected = selected.coerceAtMost(sections.lastIndex),
        onSelect = onSelect,
    )
