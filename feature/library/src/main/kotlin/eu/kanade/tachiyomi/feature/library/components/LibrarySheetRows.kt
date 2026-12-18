package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing

internal val DisplaySheetEdge = 16.dp
private val SheetBlockGap = 8.dp
private val ChoiceGap = 8.dp
private const val ARROW_EXPANDED_DEGREES = 180f
private const val STACK_FONT_SCALE = 1.3f

/** One row of a settings group in a display sheet tab. */
@Immutable
internal sealed interface SheetItem {
    /** A switch; [subtitle] explains the option, or why it is off when [isEnabled] is false. */
    data class Switch(
        val label: String,
        val isChecked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
        val subtitle: String? = null,
        val isEnabled: Boolean = true,
    ) : SheetItem

    /** A pick of one option from a menu, with the picked option shown under the label. */
    data class Menu(
        val label: String,
        val options: List<String>,
        val selected: Int,
        val onSelect: (Int) -> Unit,
    ) : SheetItem
}

/**
 * Settings that belong together as one group of M3 Expressive segmented list items: rounded cards
 * with a small gap, the outer corners rounder than the inner ones.
 */
@Suppress("UnstableCollections") // The tabs build the items once per change.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LibrarySettingsGroup(
    items: List<SheetItem>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = DisplaySheetEdge),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        items.forEachIndexed { index, item ->
            val shapes = ListItemDefaults.segmentedShapes(index = index, count = items.size)

            when (item) {
                is SheetItem.Switch -> SwitchItem(item = item, shapes = shapes)
                is SheetItem.Menu -> MenuItem(item = item, shapes = shapes)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SwitchItem(
    item: SheetItem.Switch,
    shapes: ListItemShapes,
) {
    ListItem(
        checked = item.isChecked,
        contentPadding = rowPadding(),
        onCheckedChange = item.onCheckedChange,
        enabled = item.isEnabled,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(),
        supportingContent = item.subtitle?.let { text -> { Text(text, modifier = Modifier.animateContentSize()) } },
        trailingContent = { Switch(checked = item.isChecked, onCheckedChange = null, enabled = item.isEnabled) },
        content = { Text(item.label) },
    )
}

// A pick of one option that opens in place, below the row, so it never covers its neighbours.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MenuItem(
    item: SheetItem.Menu,
    shapes: ListItemShapes,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val motion = MaterialTheme.motionScheme
    val arrow by animateFloatAsState(
        targetValue = if (isExpanded) ARROW_EXPANDED_DEGREES else 0f,
        animationSpec = motion.fastSpatialSpec(),
        label = "menu arrow",
    )

    Column {
        ListItem(
            onClick = { isExpanded = !isExpanded },
            contentPadding = rowPadding(),
            shapes = shapes,
            colors = ListItemDefaults.segmentedColors(),
            supportingContent = { Text(item.options.getOrElse(item.selected) { "" }, maxLines = 1) },
            trailingContent = {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.rotate(arrow))
            },
            content = { Text(item.label) },
        )

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            val choiceHeight = (LocalTachiSpacing.current.rowHeight - 8.dp).coerceAtLeast(MinChoiceHeight)

            Column(modifier = Modifier.selectableGroup()) {
                item.options.forEachIndexed { index, option ->
                    val pick = {
                        isExpanded = false
                        item.onSelect(index)
                    }

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = choiceHeight)
                                .selectable(selected = index == item.selected, role = Role.RadioButton, onClick = pick)
                                .padding(horizontal = DisplaySheetEdge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ChoiceGap),
                    ) {
                        RadioButton(selected = index == item.selected, onClick = null)
                        Text(text = option, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

/**
 * A pick of one option as Expressive toggle buttons that share the width and the height, the picked
 * one filled. Labels stay on one line, so at a large font scale the buttons stack in a column
 * instead of squeezing.
 */
@Suppress("UnstableCollections") // The tabs build the labels once per change.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LibrarySheetChoice(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    val isStacked = LocalDensity.current.fontScale >= STACK_FONT_SCALE

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = DisplaySheetEdge, vertical = SheetBlockGap),
        verticalArrangement = Arrangement.spacedBy(ChoiceGap),
    ) {
        title?.let { text ->
            Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        if (isStacked) {
            Column(verticalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                options.indices.forEach { index ->
                    ChoiceButton(
                        options = options,
                        index = index,
                        selected = selected,
                        onSelect = onSelect,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                options.indices.forEach { index ->
                    ChoiceButton(
                        options = options,
                        index = index,
                        selected = selected,
                        onSelect = onSelect,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Suppress("UnstableCollections") // The labels are built once per change by the tab that owns the choice.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChoiceButton(
    options: List<String>,
    index: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    ToggleButton(
        checked = index == selected,
        onCheckedChange = { onSelect(index) },
        modifier = modifier,
        shapes =
            when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            },
    ) {
        Text(
            text = options[index],
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** The title of one group of options in the display sheet. */
@Composable
internal fun LibrarySheetSection(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = DisplaySheetEdge, end = DisplaySheetEdge, top = 20.dp, bottom = 4.dp)
                .semantics { heading() },
    )
}

private val MinChoiceHeight = 40.dp
private val ItemEdge = 16.dp

// The row padding follows the app density, so the sheets pack tighter in Comfortable and Compact.
@Composable
@ReadOnlyComposable
private fun rowPadding(): PaddingValues =
    PaddingValues(horizontal = ItemEdge, vertical = LocalTachiSpacing.current.itemVertical)
