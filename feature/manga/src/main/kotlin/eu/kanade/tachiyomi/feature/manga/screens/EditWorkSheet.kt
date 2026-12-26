package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTonalButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.overlays.CoverFrameDialog
import eu.kanade.tachiyomi.feature.manga.state.CoverProblem
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupFields
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.filledFrom
import eu.kanade.tachiyomi.feature.manga.state.isCoverChanged

const val EDIT_WORK_SHEET_TAG = "edit_work_sheet"

/**
 * What J2K's `EditMangaSheet` edits, laid out as the details page: the cover beside the title and the names, then the
 * services' offers, the rest of the fields and the tags. Close and Save stay on top while they scroll. Each field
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

    TachiModalBottomSheet(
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
                EditTopBar(onCancel = close, onSave = { onEvent(EntryEditEvent.Saved(edited)) })
                EditFields(state = state, form = form, picker = picker, onPickCover = onPickCover, onEvent = onEvent)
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
private fun EditFields(
    state: WorkEditState,
    form: WorkEditForm,
    picker: CoverPickerState,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(top = scaled(4.dp)),
        verticalArrangement = Arrangement.spacedBy(scaled(12.dp)),
    ) {
        EditWorkHeader(state = state, form = form, onPickCover = onPickCover, onEvent = onEvent)
        state.coverProblem?.let { problem -> CoverProblemText(problem) }
        ServiceActions(lookup = state.lookup, form = form)
        AnimatedVisibility(
            visible = !state.lookup?.covers.isNullOrEmpty(),
            enter =
                expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                    fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
        ) {
            OfferedCovers(state = state, picker = picker, onEvent = onEvent)
        }

        LookupProblem(lookup = state.lookup, onRetry = { onEvent(EntryEditEvent.LookupRetried) })
        TachiCardGroups {
            StatusAndTypeRow(state = state, form = form)
            DescriptionRow(state = form.description, source = state.source.description)
            TachiGroupBreak()
            TagsRow(form = form, source = state.source)
        }
    }
}

@Composable
private fun EditTopBar(
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    TachiSheetHeader(
        title = stringResource(R.string.entry_edit_sheet_title),
        edge = TachiTokens.ListHorizontalMargin,
        navigation = {
            TachiIconButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.entry_edit_cancel),
                onClick = onCancel,
            )
        },
    ) {
        // The button has no room of its own around it, as an icon has.
        TachiButton(
            text = stringResource(R.string.entry_edit_save),
            onClick = onSave,
            modifier = Modifier.padding(end = scaled(12.dp)),
        )
    }
}

@Composable
private fun CoverProblemText(problem: CoverProblem) {
    Text(
        text = stringResource(problem.message),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(horizontal = scaled(16.dp)),
    )
}

// J2K's auto fill and compare; both wait for the services, which answer after the editor is up. When none has anything
// to offer, as for a work with no tracker, a line in the same room says so and the form under it stays where it was.
@Composable
private fun ServiceActions(
    lookup: EntryLookup?,
    form: WorkEditForm,
) {
    var isComparing by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = TachiTokens.TouchTarget).padding(horizontal = scaled(16.dp)),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (lookup == EntryLookup()) {
            Text(
                text = stringResource(R.string.entry_sync_no_sources),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            ServiceButtons(lookup = lookup, form = form, onCompare = { isComparing = true })
        }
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

@Composable
private fun ServiceButtons(
    lookup: EntryLookup?,
    form: WorkEditForm,
    onCompare: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(scaled(8.dp))) {
        ServiceButton(
            text = R.string.entry_edit_auto_fill,
            icon = R.drawable.ic_auto_fix_24dp,
            isEnabled = lookup != null && lookup.fields != EntryLookupFields(),
            isLoading = lookup == null,
            onClick = { lookup?.let { found -> form.fill(form.fields.filledFrom(found.fields)) } },
            modifier = Modifier.weight(1f),
        )
        ServiceButton(
            text = R.string.entry_edit_compare,
            icon = R.drawable.ic_compare_arrows_24dp,
            isEnabled = lookup != null && lookup.offers.isNotEmpty(),
            onClick = onCompare,
            modifier = Modifier.weight(1f),
        )
    }
}

@Suppress("LongParameterList") // A button with an icon, its two states and its action.
@Composable
private fun ServiceButton(
    text: Int,
    icon: Int,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val lookingUp = stringResource(R.string.entry_edit_looking_up)

    TachiTonalButton(
        onClick = onClick,
        enabled = isEnabled,
        contentPadding = PaddingValues(horizontal = scaled(12.dp), vertical = scaled(6.dp)),
        modifier = modifier,
    ) {
        if (isLoading) {
            TachiLoadingIndicator(modifier = Modifier.size(18.dp).semantics { contentDescription = lookingUp })
        } else {
            Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
        }

        Text(
            text = stringResource(text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = scaled(8.dp)),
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
        confirmButton = { TachiTextButton(onClick = onDiscard) { Text(stringResource(R.string.entry_edit_discard)) } },
        dismissButton = { TachiTextButton(onClick = onKeep) { Text(stringResource(R.string.entry_edit_keep)) } },
    )
}
