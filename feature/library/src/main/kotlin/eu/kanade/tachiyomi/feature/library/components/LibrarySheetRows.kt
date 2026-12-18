package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

internal val DisplaySheetEdge = 16.dp
private val SheetBlockGap = 8.dp
private val ChoiceGap = 8.dp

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
        onCheckedChange = item.onCheckedChange,
        enabled = item.isEnabled,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(),
        supportingContent = item.subtitle?.let { text -> { Text(text) } },
        trailingContent = { Switch(checked = item.isChecked, onCheckedChange = null, enabled = item.isEnabled) },
        content = { Text(item.label) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MenuItem(
    item: SheetItem.Menu,
    shapes: ListItemShapes,
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box {
        ListItem(
            onClick = { isExpanded = true },
            shapes = shapes,
            colors = ListItemDefaults.segmentedColors(),
            supportingContent = { Text(item.options.getOrElse(item.selected) { "" }) },
            trailingContent = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
            content = { Text(item.label) },
        )

        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            item.options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        isExpanded = false
                        item.onSelect(index)
                    },
                )
            }
        }
    }
}

/**
 * A pick of one option as Expressive toggle buttons that share the width, the picked one filled. A
 * long label wraps inside its button, so a large font never clips it.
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
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = DisplaySheetEdge, vertical = SheetBlockGap),
        verticalArrangement = Arrangement.spacedBy(ChoiceGap),
    ) {
        title?.let { text ->
            Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            options.forEachIndexed { index, option ->
                ToggleButton(
                    checked = index == selected,
                    onCheckedChange = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                    shapes =
                        when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                ) {
                    Text(text = option, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
            }
        }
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
