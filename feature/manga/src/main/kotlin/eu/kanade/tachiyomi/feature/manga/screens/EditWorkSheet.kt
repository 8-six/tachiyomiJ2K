package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupFields
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState

const val EDIT_WORK_SHEET_TAG = "edit_work_sheet"

/**
 * J2K's `EditMangaSheet`: Cancel and Save stay on top while the covers, the fields and the tags scroll. Each field
 * starts at the shown value and can go back to the source one. The cover change waits for Save with the rest.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditWorkSheet(
    state: WorkEditState,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var fields by rememberSaveable(state.key, stateSaver = WorkEditFieldsSaver) { mutableStateOf(state.current) }

    ModalBottomSheet(
        onDismissRequest = { onEvent(EntryEditEvent.Dismissed) },
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.testTag(EDIT_WORK_SHEET_TAG)) {
            EditHeader(
                onCancel = { onEvent(EntryEditEvent.Dismissed) },
                onSave = { onEvent(EntryEditEvent.Saved(fields)) },
            )
            HorizontalDivider()
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp),
            ) {
                EditCovers(state = state, onPickCover = onPickCover, onEvent = onEvent)
                DetailsHeading(found = state.lookup?.fields, onFill = { found -> fields = fields.filledFrom(found) })
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EditTextFields(fields = fields, source = state.source, onChange = { fields = it })
                    StatusField(status = fields.status, onSelect = { fields = fields.copy(status = it) })
                    TagsField(fields = fields, source = state.source, onChange = { fields = it })
                }
            }
        }
    }
}

@Composable
private fun EditHeader(
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.entry_edit_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onCancel) { Text(stringResource(R.string.entry_edit_cancel)) }
        Button(onClick = onSave) { Text(stringResource(R.string.entry_edit_save)) }
    }
}

@Composable
private fun DetailsHeading(
    found: EntryLookupFields?,
    onFill: (EntryLookupFields) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.entry_edit_details),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = { found?.let(onFill) },
            enabled = found != null && found != EntryLookupFields(),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_auto_fix_24dp),
                contentDescription = stringResource(R.string.entry_edit_auto_fill),
            )
        }
    }
}

// What the trackers said replaces the field; a detail nothing was said about stays.
internal fun WorkEditFields.filledFrom(found: EntryLookupFields): WorkEditFields =
    copy(
        title = found.title ?: title,
        author = found.author ?: author,
        artist = found.artist ?: artist,
        description = found.description ?: description,
        status = found.status ?: status,
        genres = found.genres ?: genres,
    )
