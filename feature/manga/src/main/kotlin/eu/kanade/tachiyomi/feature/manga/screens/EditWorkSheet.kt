package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.overlays.CoverFrameDialog
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupFields
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.filledFrom
import eu.kanade.tachiyomi.feature.manga.state.isCoverChanged

const val EDIT_WORK_SHEET_TAG = "edit_work_sheet"

/**
 * J2K's `EditMangaSheet`: Cancel and Save stay on top while the covers, the fields and the tags scroll. Each field
 * starts at the shown value and can go back to the source one. The cover change waits for Save with the rest, and
 * leaving with something changed asks first.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditWorkSheet(
    state: WorkEditState,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = rememberSaveable(state.key, saver = WorkEditForm.Saver) { WorkEditForm(state.current) }
    var isDiscardAsked by rememberSaveable { mutableStateOf(false) }
    val picker = rememberSaveable(state.key, saver = CoverPickerState.Saver) { CoverPickerState() }
    val edited = form.fields.withTags(form.tag.text.toString())
    val isChanged by rememberUpdatedState(edited != state.current || state.isCoverChanged)
    val close = { if (isChanged) isDiscardAsked = true else onEvent(EntryEditEvent.Dismissed) }

    ModalBottomSheet(
        onDismissRequest = { onEvent(EntryEditEvent.Dismissed) },
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = remember { setOf(SheetValue.Hidden, SheetValue.Expanded) },
                // A swipe, a tap outside or back stops here while something would be lost.
                confirmValueChange = { target ->
                    val isAllowed = target != SheetValue.Hidden || !isChanged

                    if (!isAllowed) isDiscardAsked = true
                    isAllowed
                },
            ),
        modifier = modifier,
    ) {
        if (picker.isGalleryOpen) {
            EditCoverGallery(state = state, picker = picker, onEvent = onEvent)
        } else {
            Column(modifier = Modifier.testTag(EDIT_WORK_SHEET_TAG)) {
                EditHeader(onCancel = close, onSave = { onEvent(EntryEditEvent.Saved(edited)) })
                HorizontalDivider()
                Column(
                    modifier =
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .navigationBarsPadding()
                            .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EditCovers(state = state, picker = picker, onPickCover = onPickCover, onEvent = onEvent)
                    DetailsCard(state = state, form = form)
                    TagsCard(form = form, source = state.source)
                }
            }
        }
    }

    state.framing?.let { picked -> CoverFrameDialog(file = picked, onEvent = onEvent) }

    if (isDiscardAsked) {
        DiscardDialog(
            onDiscard = { onEvent(EntryEditEvent.Dismissed) },
            onKeep = { isDiscardAsked = false },
        )
    }
}

@Composable
private fun EditHeader(
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.entry_edit_sheet_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onCancel) { Text(stringResource(R.string.entry_edit_cancel)) }
        Button(onClick = onSave) { Text(stringResource(R.string.entry_edit_save)) }
    }
}

@Composable
private fun DetailsCard(
    state: WorkEditState,
    form: WorkEditForm,
) {
    val lookup = state.lookup
    var isComparing by rememberSaveable { mutableStateOf(false) }

    EditCard(
        title = stringResource(R.string.entry_edit_details),
        actions = {
            LookupActions(
                lookup = lookup,
                onFill = { found -> form.fill(form.fields.filledFrom(found)) },
                onCompare = { isComparing = true },
            )
        },
    ) {
        EditTextFields(form = form, source = state.source)
        StatusField(
            status = form.status,
            source = state.source.status,
            onSelect = { status -> form.status = status },
        )
        SeriesTypeField(state = state, form = form)
    }

    if (isComparing && lookup != null) {
        EditWorkCompareDialog(
            lookup = lookup,
            current = form.fields,
            onApply = { chosen ->
                isComparing = false
                form.fill(chosen)
            },
            onDismiss = { isComparing = false },
        )
    }
}

// J2K's compare and auto fill; both wait for the services, which answer after the editor is up.
@Composable
private fun RowScope.LookupActions(
    lookup: EntryLookup?,
    onFill: (EntryLookupFields) -> Unit,
    onCompare: () -> Unit,
) {
    IconButton(onClick = onCompare, enabled = lookup != null && lookup.offers.isNotEmpty()) {
        Icon(
            painter = painterResource(R.drawable.ic_compare_arrows_24dp),
            contentDescription = stringResource(R.string.entry_edit_compare),
        )
    }

    IconButton(
        onClick = { lookup?.let { found -> onFill(found.fields) } },
        enabled = lookup != null && lookup.fields != EntryLookupFields(),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_auto_fix_24dp),
            contentDescription = stringResource(R.string.entry_edit_auto_fill),
        )
    }
}

@Composable
private fun DiscardDialog(
    onDiscard: () -> Unit,
    onKeep: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.entry_edit_discard_title)) },
        text = { Text(stringResource(R.string.entry_edit_discard_message)) },
        confirmButton = { TextButton(onClick = onDiscard) { Text(stringResource(R.string.entry_edit_discard)) } },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(R.string.entry_edit_keep)) } },
    )
}
