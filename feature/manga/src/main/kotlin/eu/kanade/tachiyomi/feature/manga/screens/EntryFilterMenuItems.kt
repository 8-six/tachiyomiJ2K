package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.chapter.ScanlatorEdit
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterFilter
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryListSettings
import eu.kanade.tachiyomi.feature.manga.state.EntryScanlators
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent

private const val HALF_TURN = 180f

@Composable
internal fun ColumnScope.SortItems(
    settings: EntryListSettings,
    onEvent: (EntryListEvent) -> Unit,
) {
    val shown = settings.shown

    MenuHeading(text = R.string.entry_sort)

    ChapterSortOrder.entries.forEach { sort ->
        val isSelected = shown.sort == sort

        SortItem(
            label = stringResource(sort.label),
            isSelected = isSelected,
            isDescending = shown.isDescending,
            onClick = {
                // The active order's arrow turns; another order keeps the direction.
                onEvent(
                    EntryListEvent.SortChanged(
                        sort = sort,
                        isDescending = if (isSelected) !shown.isDescending else shown.isDescending,
                    ),
                )
            },
        )
    }
}

@Composable
private fun SortItem(
    label: String,
    isSelected: Boolean,
    isDescending: Boolean,
    onClick: () -> Unit,
) {
    val direction =
        stringResource(if (isDescending) R.string.entry_sort_descending else R.string.entry_sort_ascending)
    val rotation by animateFloatAsState(
        targetValue = if (isDescending) 0f else HALF_TURN,
        animationSpec = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "direction",
    )

    TachiMenuItem(
        text = {
            Text(
                text = label,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        },
        trailingIcon = {
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_downward_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.rotate(rotation),
                )
            }
        },
        onClick = onClick,
        modifier =
            Modifier.semantics {
                role = Role.RadioButton
                selected = isSelected

                if (isSelected) stateDescription = direction
            },
    )
}

@Composable
internal fun ColumnScope.FilterItems(
    settings: EntryListSettings,
    onEvent: (EntryListEvent) -> Unit,
) {
    MenuHeading(text = R.string.entry_filter)

    EntryChapterFilter.entries.forEach { filter ->
        val state = settings.stateOf(filter)

        CheckItem(
            label = stringResource(filter.label(state)),
            isChecked = state != ChapterTriState.ANY,
            onChange = { onEvent(EntryListEvent.FilterChanged(filter = filter, state = state.next)) },
        )
    }
}

@Composable
internal fun ColumnScope.ListItems(
    settings: EntryListSettings,
    suggestions: EntrySuggestions,
    actions: EntryActions,
) {
    CheckItem(
        label = stringResource(R.string.entry_hide_titles),
        isChecked = settings.shown.isTitleHidden,
        onChange = { isHidden -> actions.onListEvent(EntryListEvent.TitlesHidden(isHidden)) },
    )
    CheckItem(
        label = stringResource(R.string.entry_show_hidden_chapters),
        isChecked = settings.isHiddenShown,
        onChange = { isShown -> actions.onListEvent(EntryListEvent.HiddenShown(isShown)) },
    )

    if (suggestions.isRowToggleable) {
        CheckItem(
            label = stringResource(R.string.entry_suggestions_switch),
            isChecked = suggestions.isRowEnabled,
            onChange = { isEnabled -> actions.onSuggestionsEvent(EntrySuggestionsEvent.RowToggled(isEnabled)) },
        )
    }
}

@Composable
internal fun ColumnScope.ScanlatorItems(
    scanlators: EntryScanlators,
    onEvent: (EntryListEvent) -> Unit,
    onOrder: () -> Unit,
) {
    ActionItem(
        label = R.string.entry_scanlators_order,
        icon = painterResource(R.drawable.ic_sort_24dp),
        onClick = onOrder,
    )
    TachiDivider()

    scanlators.order.forEach { name ->
        CheckItem(
            label = name,
            isChecked = name !in scanlators.hidden,
            onChange = { isShown ->
                val hidden = if (isShown) scanlators.hidden - name else scanlators.hidden + name

                onEvent(
                    EntryListEvent.ScanlatorsSaved(
                        ScanlatorEdit(mergeMode = scanlators.mergeMode, priority = null, hidden = hidden),
                    ),
                )
            },
        )
    }
}

// The sort and the filters each follow the default until the work gets its own.
@Composable
internal fun ColumnScope.DefaultItems(
    settings: EntryListSettings,
    onPick: (EntryListEvent) -> Unit,
) {
    if (settings.isLocalSort) {
        MenuHeading(text = R.string.entry_default_sort)
        SetAsDefaultItem(onClick = { onPick(EntryListEvent.SortSetAsDefault) })
        ResetItem(onClick = { onPick(EntryListEvent.SortReset) })
    }

    if (settings.isLocalSort && settings.isLocalFilter) TachiDivider()

    if (settings.isLocalFilter) {
        MenuHeading(text = R.string.entry_default_filters)
        SetAsDefaultItem(onClick = { onPick(EntryListEvent.FiltersSetAsDefault) })
        ResetItem(onClick = { onPick(EntryListEvent.FiltersReset) })
    }
}

@Composable
private fun SetAsDefaultItem(onClick: () -> Unit) {
    ActionItem(
        label = R.string.entry_set_as_default,
        icon = rememberVectorPainter(Icons.Filled.Check),
        onClick = onClick,
    )
}

@Composable
private fun ResetItem(onClick: () -> Unit) {
    ActionItem(
        label = R.string.entry_reset,
        icon = painterResource(R.drawable.ic_history_24dp),
        onClick = onClick,
    )
}

@Composable
private fun MenuHeading(text: Int) {
    val spacing = LocalTachiSpacing.current

    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .padding(start = spacing.medium, top = spacing.small, end = spacing.medium)
                .semantics { heading() },
    )
}

@Composable
private fun CheckItem(
    label: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    TachiMenuItem(
        text = { Text(label) },
        trailingIcon = { TachiCheckbox(checked = isChecked) },
        onClick = { onChange(!isChecked) },
        modifier =
            Modifier.semantics {
                role = Role.Checkbox
                toggleableState = ToggleableState(isChecked)
            },
    )
}

@Composable
private fun ActionItem(
    label: Int,
    icon: Painter,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
    )
}

// J2K's filter boxes cycle through off, only these, and all but these.
private val ChapterTriState.next: ChapterTriState
    get() =
        when (this) {
            ChapterTriState.ANY -> ChapterTriState.INCLUDE
            ChapterTriState.INCLUDE -> ChapterTriState.EXCLUDE
            ChapterTriState.EXCLUDE -> ChapterTriState.ANY
        }

private val ChapterSortOrder.label: Int
    get() =
        when (this) {
            ChapterSortOrder.SOURCE -> R.string.entry_sort_source
            ChapterSortOrder.NUMBER -> R.string.entry_sort_number
            ChapterSortOrder.UPLOAD_DATE -> R.string.entry_sort_upload_date
        }
