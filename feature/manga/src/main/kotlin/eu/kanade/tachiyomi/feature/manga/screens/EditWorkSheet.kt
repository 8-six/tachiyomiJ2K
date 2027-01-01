package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiSheetPages
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.overlays.PickedCoverFrame
import eu.kanade.tachiyomi.feature.manga.overlays.ShownCoverFrame
import eu.kanade.tachiyomi.feature.manga.state.CoverProblem
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.coverModel
import eu.kanade.tachiyomi.feature.manga.state.isCoverChanged
import eu.kanade.tachiyomi.feature.manga.state.offeredCoverUrl
import eu.kanade.tachiyomi.core.ui.R as UiR

const val EDIT_WORK_SHEET_TAG = "edit_work_sheet"

private const val TITLE_MAX_LINES = 3

/**
 * What J2K's `EditMangaSheet` edits: the covers to swipe through, what the services offer, the fields and the tags.
 * Close and Save stay on top while they scroll. Each field starts at the shown value and can go back to the source one.
 * The cover change waits for Save with the rest, and leaving with something changed asks first. All the covers, the
 * frame and the comparison take the place of the fields, and back returns to them.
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
    val sheet = rememberSaveable(state.key, saver = EditSheetState.Saver) { EditSheetState() }
    // Kept here, so the fields are where they were after another page.
    val scroll = rememberScrollState()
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
        EditSheetPages(state = state, form = form, sheet = sheet, onEvent = onEvent) {
            Column(modifier = Modifier.testTag(EDIT_WORK_SHEET_TAG)) {
                EditTopBar(onCancel = close, onSave = { onEvent(EntryEditEvent.Saved(edited)) })
                EditFields(
                    state = state,
                    form = form,
                    sheet = sheet,
                    scroll = scroll,
                    onPickCover = onPickCover,
                    onEvent = onEvent,
                )
            }
        }
    }

    if (isDiscardAsked) {
        DiscardDialog(
            onDiscard = { onEvent(EntryEditEvent.Dismissed) },
            onKeep = { isDiscardAsked = false },
        )
    }
}

// Kept together, so the page that leaves still has what it showed.
@Immutable
private data class EditSheetContent(
    val state: WorkEditState,
    val page: EditSheetPage,
)

@Composable
private fun EditSheetPages(
    state: WorkEditState,
    form: WorkEditForm,
    sheet: EditSheetState,
    onEvent: (EntryEditEvent) -> Unit,
    fields: @Composable () -> Unit,
) {
    // A comparison lasts as long as what the services offer.
    val page = sheet.page.takeUnless { it == EditSheetPage.COMPARE && state.lookup == null } ?: EditSheetPage.FIELDS

    TachiSheetPages(
        state = EditSheetContent(state = state, page = page),
        // A picked image is framed before anything else.
        pageOf = { shown -> shown.state.framing ?: shown.page },
    ) { shown ->
        EditSheetPageContent(content = shown, form = form, sheet = sheet, onEvent = onEvent, fields = fields)
    }
}

@Composable
private fun EditSheetPageContent(
    content: EditSheetContent,
    form: WorkEditForm,
    sheet: EditSheetState,
    onEvent: (EntryEditEvent) -> Unit,
    fields: @Composable () -> Unit,
) {
    val state = content.state
    val framing = state.framing
    val lookup = state.lookup

    when {
        framing != null -> {
            PickedCoverFrame(file = framing, onEvent = onEvent)
        }

        content.page == EditSheetPage.FRAME -> {
            ShownCoverFrame(model = state.coverModel, onEvent = onEvent, onClose = sheet::close)
        }

        content.page == EditSheetPage.COVERS -> {
            EditCoverGallery(state = state, sheet = sheet, onEvent = onEvent)
        }

        content.page == EditSheetPage.COMPARE && lookup != null -> {
            EditWorkCompare(
                lookup = lookup,
                current = form.fields,
                onApply = { chosen ->
                    form.fill(chosen)
                    sheet.close()
                },
                onBack = sheet::close,
            )
        }

        else -> {
            fields()
        }
    }
}

@Suppress("LongParameterList") // The edit, what was typed, where the user is and the two ways out.
@Composable
private fun EditFields(
    state: WorkEditState,
    form: WorkEditForm,
    sheet: EditSheetState,
    scroll: ScrollState,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
) {
    val lookup = state.lookup

    CompositionLocalProvider(LocalBringIntoViewSpec provides rememberFieldRoom(scaled(12.dp))) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(scroll)
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(top = scaled(4.dp)),
            verticalArrangement = Arrangement.spacedBy(scaled(12.dp)),
        ) {
            CoverCarousel(state = state, sort = sheet.sort, onEvent = onEvent)
            state.coverProblem?.let { problem -> CoverProblemText(problem) }
            Column(
                modifier = Modifier.padding(horizontal = TachiTokens.CardMargin),
                verticalArrangement = Arrangement.spacedBy(scaled(8.dp)),
            ) {
                EditWorkCoverActions(
                    state = state,
                    onPickCover = onPickCover,
                    onPage = { page -> sheet.page = page },
                    onEvent = onEvent,
                )
                EditWorkServiceActions(
                    lookup = lookup,
                    form = form,
                    coverUrl = state.offeredCoverUrl,
                    onCover = { url -> onEvent(EntryEditEvent.CoverChosen(url)) },
                    onCompare = { sheet.page = EditSheetPage.COMPARE },
                )
            }

            LookupProblem(lookup = lookup, onRetry = { onEvent(EntryEditEvent.LookupRetried) })
            TextFields(state = state, form = form)
        }
    }
}

// Scrolls to a field with [room] around it: on its own, only the line being typed gets clear of the keyboard.
@Composable
private fun rememberFieldRoom(room: Dp): BringIntoViewSpec {
    val around = with(LocalDensity.current) { room.toPx() }

    return remember(around) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float,
            ): Float =
                super.calculateScrollDistance(
                    offset = offset - around,
                    size = size + 2 * around,
                    containerSize = containerSize,
                )
        }
    }
}

@Composable
private fun TextFields(
    state: WorkEditState,
    form: WorkEditForm,
) {
    val source = state.source

    TachiCardGroups {
        EditTextRow(
            state = form.title,
            source = source.title,
            label = R.string.entry_edit_title,
            maxLines = TITLE_MAX_LINES,
        )
        EditTextRow(state = form.author, source = source.author, label = R.string.entry_edit_author)
        EditTextRow(state = form.artist, source = source.artist, label = R.string.entry_edit_artist)
        StatusRow(state = state, form = form)

        if (state.kind == MediaKind.MANGA) SeriesTypeRow(state = state, form = form)

        DescriptionRow(state = form.description, source = source.description)
        TagsRow(form = form, source = source)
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
                contentDescription = stringResource(UiR.string.ui_cancel),
                onClick = onCancel,
            )
        },
    ) {
        // The button has no room of its own around it, as an icon has.
        TachiButton(
            text = stringResource(UiR.string.ui_save),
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
