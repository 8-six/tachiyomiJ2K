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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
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
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.feature.browse.state.SourceFilterPath
import eu.kanade.tachiyomi.feature.browse.state.TriStateValue

private val RowPadding = 16.dp
private val ChildPadding = 32.dp
private val RowGap = 16.dp

/** One row of J2K's filter sheet; a group or a sort opens to show its children. */
@Composable
internal fun SourceFilterRow(
    filter: SourceFilter,
    path: SourceFilterPath,
    onEvent: (SourceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onChange = { changed: SourceFilter -> onEvent(SourceEvent.FilterChanged(path = path, filter = changed)) }
    val start = if (path.child == null) RowPadding else ChildPadding

    when (filter) {
        is SourceFilter.Header -> {
            Text(
                text = filter.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = modifier.fillMaxWidth().padding(start = start, end = RowPadding, top = RowPadding),
            )
        }

        is SourceFilter.Separator -> {
            TachiDivider(modifier = modifier.padding(vertical = 8.dp))
        }

        is SourceFilter.Text -> {
            TachiTextField(
                value = filter.text,
                onValueChange = { text -> onChange(filter.copy(text = text)) },
                label = { Text(text = filter.name) },
                singleLine = true,
                modifier = modifier.fillMaxWidth().padding(start = start, end = RowPadding, top = 4.dp, bottom = 4.dp),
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
    val colors = MaterialTheme.colorScheme
    val toggle =
        Modifier.toggleable(value = filter.isChecked, role = Role.Checkbox) { checked ->
            onChange(filter.copy(isChecked = checked))
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .then(toggle)
                .padding(start = start, end = RowPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        CheckIcon(
            icon = if (filter.isChecked) R.drawable.ic_check_box_24dp else R.drawable.ic_check_box_blank_24dp,
            tint = if (filter.isChecked) colors.primary else colors.onSurfaceVariant,
        )
        Text(text = filter.name, style = MaterialTheme.typography.bodyLarge)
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
                .heightIn(min = TachiTokens.TouchTarget)
                .clickable(role = Role.Checkbox) { onChange(filter.copy(state = filter.state.next())) }
                .then(semantics)
                .padding(start = start, end = RowPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RowGap),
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
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val selected = filter.options.getOrNull(filter.selected).orEmpty()

    val semantics =
        Modifier.clearAndSetSemantics {
            contentDescription = filter.name
            stateDescription = selected
            role = Role.DropdownList
        }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget)
                    .clickable(role = Role.DropdownList) { isExpanded = true }
                    .then(semantics)
                    .padding(start = start, end = RowPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RowGap),
        ) {
            Text(text = filter.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                text = selected,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
        }

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            filter.options.forEachIndexed { index, option ->
                TachiMenuItem(
                    text = { Text(text = option) },
                    onClick = {
                        isExpanded = false
                        onChange(filter.copy(selected = index))
                    },
                )
            }
        }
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
                    .heightIn(min = TachiTokens.TouchTarget)
                    .clickable { onChange(filter.copy(selection = SourceFilter.SortSelection(index, isAscendingNext))) }
                    .then(semantics)
                    .padding(start = ChildPadding, end = RowPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RowGap),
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
                    .heightIn(min = TachiTokens.TouchTarget)
                    .clickable { isExpanded = !isExpanded }
                    .padding(start = start, end = RowPadding),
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
