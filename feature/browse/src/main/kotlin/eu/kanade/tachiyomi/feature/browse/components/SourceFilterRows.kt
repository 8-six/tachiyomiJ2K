package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.feature.browse.state.SourceFilterPath
import eu.kanade.tachiyomi.feature.browse.state.TriStateValue

private val RowPadding = 16.dp
private val ChildPadding = 32.dp
private val RowGap = 16.dp

// Filter rows keep the density's row height (40 dp in Compact), while Compose widens the touch bounds of
// Modifier.clickable and the choice rows' toggleable to 48 dp, as it does for TachiListItem.

/** One row of J2K's filter sheet; a group or a sort opens to show its children. */
@Composable
internal fun SourceFilterRow(
    filter: SourceFilter,
    path: SourceFilterPath,
    onEvent: (SourceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onChange = { changed: SourceFilter -> onEvent(SourceEvent.FilterChanged(path = path, filter = changed)) }
    val end = scaled(RowPadding)
    val start = if (path.child == null) end else scaled(ChildPadding)

    when (filter) {
        is SourceFilter.Header -> {
            TachiHeadingText(
                text = filter.name,
                modifier = modifier.fillMaxWidth().padding(start = start, end = end, top = end),
            )
        }

        is SourceFilter.Separator -> {
            TachiDivider(modifier = modifier.padding(vertical = scaled(8.dp)))
        }

        is SourceFilter.Text -> {
            TachiTextField(
                value = filter.text,
                onValueChange = { text -> onChange(filter.copy(text = text)) },
                label = { Text(text = filter.name) },
                singleLine = true,
                modifier = modifier.fillMaxWidth().padding(vertical = scaled(4.dp)).padding(start = start, end = end),
            )
        }

        is SourceFilter.CheckBox -> {
            CheckBoxRow(filter = filter, start = start, onChange = onChange, modifier = modifier)
        }

        is SourceFilter.TriState -> {
            TriStateRow(filter = filter, start = start, onChange = onChange, modifier = modifier)
        }

        is SourceFilter.Select -> {
            SelectRow(filter = filter, start = start, onChange = onChange, modifier = modifier)
        }

        is SourceFilter.Sort -> {
            Expandable(title = filter.name, start = start, modifier = modifier) {
                SortOptions(filter = filter, onChange = onChange)
            }
        }

        is SourceFilter.Group -> {
            Expandable(title = filter.name, start = start, modifier = modifier) {
                filter.children.forEachIndexed { index, child ->
                    SourceFilterRow(
                        filter = child,
                        path = SourceFilterPath(index = path.index, child = index),
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckBoxRow(
    filter: SourceFilter.CheckBox,
    start: Dp,
    onChange: (SourceFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val edge = scaled(RowPadding)

    TachiCheckRow(
        isChecked = filter.isChecked,
        onCheckedChange = { isChecked -> onChange(filter.copy(isChecked = isChecked)) },
        modifier = modifier.padding(start = start - edge),
        edge = edge,
    ) {
        Text(text = filter.name)
    }
}

@Composable
private fun TriStateRow(
    filter: SourceFilter.TriState,
    start: Dp,
    onChange: (SourceFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description =
        when (filter.state) {
            TriStateValue.IGNORE -> filter.name
            TriStateValue.INCLUDE -> stringResource(R.string.source_filter_included, filter.name)
            TriStateValue.EXCLUDE -> stringResource(R.string.source_filter_excluded, filter.name)
        }

    val icon =
        when (filter.state) {
            TriStateValue.IGNORE -> R.drawable.ic_check_box_blank_24dp
            TriStateValue.INCLUDE -> R.drawable.ic_check_box_24dp
            TriStateValue.EXCLUDE -> R.drawable.ic_check_box_excluded_24dp
        }

    val tint =
        when (filter.state) {
            TriStateValue.IGNORE -> MaterialTheme.colorScheme.onSurfaceVariant
            TriStateValue.INCLUDE -> MaterialTheme.colorScheme.primary
            TriStateValue.EXCLUDE -> MaterialTheme.colorScheme.error
        }

    val semantics =
        Modifier.clearAndSetSemantics {
            contentDescription = description
            role = Role.Checkbox
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .clickable(role = Role.Checkbox) { onChange(filter.copy(state = filter.state.next())) }
                .then(semantics)
                .padding(start = start, end = scaled(RowPadding)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(scaled(RowGap)),
    ) {
        CheckIcon(icon = icon, tint = tint)
        Text(text = filter.name, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SelectRow(
    filter: SourceFilter.Select,
    start: Dp,
    onChange: (SourceFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val selected = filter.options.getOrNull(filter.selected).orEmpty()

    val semantics =
        Modifier.clearAndSetSemantics {
            contentDescription = filter.name
            stateDescription = selected
            role = Role.DropdownList
        }

    TachiListItem(
        modifier = modifier.clickable(role = Role.DropdownList) { isOpen = true }.then(semantics),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        startEdge = start,
        supportingContent = { Text(text = selected, color = MaterialTheme.colorScheme.primary) },
    ) {
        Text(text = filter.name)
    }

    if (isOpen) {
        TachiChoiceDialog(
            title = filter.name,
            options = filter.options,
            selected = filter.selected,
            onSelect = { index ->
                isOpen = false
                onChange(filter.copy(selected = index))
            },
            onDismiss = { isOpen = false },
        )
    }
}

@Composable
private fun SortOptions(
    filter: SourceFilter.Sort,
    onChange: (SourceFilter) -> Unit,
) {
    filter.options.forEachIndexed { index, option ->
        val selection = filter.selection?.takeIf { it.index == index }
        val description =
            when {
                selection == null -> option
                selection.isAscending -> stringResource(R.string.source_sort_ascending, option)
                else -> stringResource(R.string.source_sort_descending, option)
            }

        // A tap on the chosen order turns it around; another order starts descending, as in J2K.
        val isAscendingNext = selection != null && !selection.isAscending
        val semantics =
            Modifier.clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = LocalTachiSpacing.current.rowHeight)
                    .clickable { onChange(filter.copy(selection = SourceFilter.SortSelection(index, isAscendingNext))) }
                    .then(semantics)
                    .padding(start = scaled(ChildPadding), end = scaled(RowPadding)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(scaled(RowGap)),
        ) {
            Box(modifier = Modifier.size(TachiTokens.Icon)) {
                if (selection != null) {
                    val arrow =
                        if (selection.isAscending) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown

                    Icon(
                        imageVector = arrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Text(text = option, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun Expandable(
    title: String,
    start: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = LocalTachiSpacing.current.rowHeight)
                    .clickable { isExpanded = !isExpanded }
                    .padding(start = start, end = scaled(RowPadding)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
            )
        }

        if (isExpanded) content()
    }
}

@Composable
private fun CheckIcon(
    icon: Int,
    tint: Color,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(TachiTokens.Icon),
    )
}
