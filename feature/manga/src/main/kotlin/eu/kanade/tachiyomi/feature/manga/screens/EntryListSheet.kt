package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterFilter
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryListSettings

const val ENTRY_LIST_SHEET_TAG = "entry_list_sheet"
const val ENTRY_SUGGESTIONS_SWITCH_TAG = "entry_suggestions_switch"

private val SheetEdge = 16.dp

// A text button pads its label by 12 dp, so this lines the label up with the headings.
private val ButtonEdge = 4.dp
private const val HALF_TURN = 180f

/** J2K's chapter sort and filter sheet, opened from the filter button of the details screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryListSheet(
    settings: EntryListSettings,
    onEvent: (EntryListEvent) -> Unit,
    /** Opens the scanlator dialog; null hides the button when the chapters have one scanlator or none. */
    onScanlators: (() -> Unit)?,
    suggestionsSwitch: EntrySuggestionsSwitch?,
    onDismiss: () -> Unit,
) {
    TachiModalBottomSheet(onDismissRequest = onDismiss) {
        EntryListSheetContent(
            settings = settings,
            onEvent = onEvent,
            onScanlators = onScanlators,
            suggestionsSwitch = suggestionsSwitch,
        )
    }
}

@Composable
internal fun EntryListSheetContent(
    settings: EntryListSettings,
    onEvent: (EntryListEvent) -> Unit,
    onScanlators: (() -> Unit)?,
    modifier: Modifier = Modifier,
    suggestionsSwitch: EntrySuggestionsSwitch? = null,
) {
    val shown = settings.shown

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = SheetEdge)
                .testTag(ENTRY_LIST_SHEET_TAG),
    ) {
        TachiSheetHeader(title = stringResource(R.string.entry_filter_and_sort))

        SheetHeading(text = stringResource(R.string.entry_sort))

        ChapterSortOrder.entries.forEach { sort ->
            val isSelected = shown.sort == sort

            SortRow(
                label = stringResource(sort.label()),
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

        DefaultButtons(
            isLocal = settings.isLocalSort,
            onSetAsDefault = { onEvent(EntryListEvent.SortSetAsDefault) },
            onReset = { onEvent(EntryListEvent.SortReset) },
        )

        FilterSection(settings = settings, onEvent = onEvent)

        if (onScanlators != null) {
            TextButton(onClick = onScanlators, modifier = Modifier.padding(horizontal = ButtonEdge)) {
                Text(stringResource(R.string.entry_scanlators))
            }
        }

        // J2K's switch sits under the sort and filters, for the catalogue sources that can be searched.
        if (suggestionsSwitch != null) {
            SwitchRow(
                label = stringResource(R.string.entry_suggestions_switch),
                isChecked = suggestionsSwitch.isChecked,
                onChange = suggestionsSwitch.onChange,
            )
        }
    }
}

@Composable
private fun FilterSection(
    settings: EntryListSettings,
    onEvent: (EntryListEvent) -> Unit,
) {
    val shown = settings.shown

    Column {
        SheetHeading(text = stringResource(R.string.entry_filter))

        TriStateRow(
            label = stringResource(R.string.entry_filter_unread),
            state = shown.unread,
            onChange = { state ->
                onEvent(EntryListEvent.FilterChanged(filter = EntryChapterFilter.UNREAD, state = state))
            },
        )
        TriStateRow(
            label = stringResource(R.string.entry_filter_downloaded),
            state = shown.downloaded,
            onChange = { state ->
                onEvent(EntryListEvent.FilterChanged(filter = EntryChapterFilter.DOWNLOADED, state = state))
            },
        )
        TriStateRow(
            label = stringResource(R.string.entry_filter_bookmarked),
            state = shown.bookmarked,
            onChange = { state ->
                onEvent(EntryListEvent.FilterChanged(filter = EntryChapterFilter.BOOKMARKED, state = state))
            },
        )
        CheckRow(
            label = stringResource(R.string.entry_hide_titles),
            isChecked = shown.isTitleHidden,
            onChange = { isHidden -> onEvent(EntryListEvent.TitlesHidden(isHidden)) },
        )
        CheckRow(
            label = stringResource(R.string.entry_show_hidden_chapters),
            isChecked = settings.isHiddenShown,
            onChange = { isShown -> onEvent(EntryListEvent.HiddenShown(isShown)) },
        )

        DefaultButtons(
            isLocal = settings.isLocalFilter,
            onSetAsDefault = { onEvent(EntryListEvent.FiltersSetAsDefault) },
            onReset = { onEvent(EntryListEvent.FiltersReset) },
        )
    }
}

@Composable
private fun SheetHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = SheetEdge, vertical = 8.dp),
    )
}

@Composable
private fun SortRow(
    label: String,
    isSelected: Boolean,
    isDescending: Boolean,
    onClick: () -> Unit,
) {
    val direction =
        stringResource(if (isDescending) R.string.entry_sort_descending else R.string.entry_sort_ascending)
    val rotation by animateFloatAsState(
        targetValue = if (isDescending) 0f else HALF_TURN,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "direction",
    )

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
                .semantics { if (isSelected) stateDescription = direction }
                .padding(horizontal = SheetEdge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(TachiTokens.Icon)) {
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_downward_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.rotate(rotation),
                )
            }
        }

        Text(
            text = label,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = SheetEdge),
        )
    }
}

@Composable
private fun CheckRow(
    label: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .toggleable(value = isChecked, onValueChange = onChange, role = Role.Checkbox)
                .padding(horizontal = SheetEdge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = isChecked, onCheckedChange = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = SheetEdge),
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .toggleable(value = isChecked, onValueChange = onChange, role = Role.Switch)
                .padding(horizontal = SheetEdge)
                .testTag(ENTRY_SUGGESTIONS_SWITCH_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = SheetEdge),
        )
        Switch(checked = isChecked, onCheckedChange = null)
    }
}

// J2K's filter boxes cycle through off, only these, and all but these.
@Composable
private fun TriStateRow(
    label: String,
    state: ChapterTriState,
    onChange: (ChapterTriState) -> Unit,
) {
    val next =
        when (state) {
            ChapterTriState.ANY -> ChapterTriState.INCLUDE
            ChapterTriState.INCLUDE -> ChapterTriState.EXCLUDE
            ChapterTriState.EXCLUDE -> ChapterTriState.ANY
        }

    val toggle =
        when (state) {
            ChapterTriState.ANY -> ToggleableState.Off
            ChapterTriState.INCLUDE -> ToggleableState.On
            ChapterTriState.EXCLUDE -> ToggleableState.Indeterminate
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .triStateToggleable(state = toggle, onClick = { onChange(next) }, role = Role.Checkbox)
                .padding(horizontal = SheetEdge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriStateCheckbox(state = toggle, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = SheetEdge),
        )
    }
}

// J2K offers "Set as default" while the work has its own choice, and a way back to the global one.
@Composable
private fun DefaultButtons(
    isLocal: Boolean,
    onSetAsDefault: () -> Unit,
    onReset: () -> Unit,
) {
    if (isLocal) {
        FlowRow(
            modifier = Modifier.padding(horizontal = ButtonEdge),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(onClick = onSetAsDefault) { Text(stringResource(R.string.entry_set_as_default)) }
            TextButton(onClick = onReset) { Text(stringResource(R.string.entry_reset)) }
        }
    }
}

private fun ChapterSortOrder.label(): Int =
    when (this) {
        ChapterSortOrder.SOURCE -> R.string.entry_sort_source
        ChapterSortOrder.NUMBER -> R.string.entry_sort_number
        ChapterSortOrder.UPLOAD_DATE -> R.string.entry_sort_upload_date
    }

@Preview
@Composable
private fun EntryListSheetPreview() {
    TachiTheme(dynamicColor = false) {
        EntryListSheetContent(
            settings = EntryListSettings(isLocalSort = true),
            onEvent = {},
            onScanlators = {},
            suggestionsSwitch = EntrySuggestionsSwitch(isChecked = true, onChange = {}),
        )
    }
}
