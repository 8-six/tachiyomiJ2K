package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.CoverProblem
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.coverModel
import eu.kanade.tachiyomi.feature.manga.state.isCoverResettable

const val EDIT_WORK_DIALOG_TAG = "edit_work_dialog"

private const val DESCRIPTION_MIN_LINES = 3

/**
 * J2K's edit dialog: each field starts at the shown value and hints the source one, which a blank field
 * falls back to. The cover change waits for Save with the rest.
 */
@Composable
fun EditWorkDialog(
    state: WorkEditState,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var fields by rememberSaveable(state.key, stateSaver = WorkEditFieldsSaver) { mutableStateOf(state.current) }

    AlertDialog(
        onDismissRequest = { onEvent(EntryEditEvent.Dismissed) },
        modifier = modifier,
        title = { Text(stringResource(R.string.entry_edit_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(TachiTokens.GridGap),
            ) {
                EditCover(
                    state = state,
                    onPickCover = onPickCover,
                    onResetCover = { onEvent(EntryEditEvent.CoverReset) },
                )
                EditTextFields(fields = fields, source = state.source, onChange = { fields = it })
                StatusField(status = fields.status, onSelect = { fields = fields.copy(status = it) })
                GenresField(fields = fields, source = state.source, onChange = { fields = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(EntryEditEvent.Saved(fields)) }) {
                Text(stringResource(R.string.entry_edit_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(EntryEditEvent.Dismissed) }) {
                Text(stringResource(R.string.entry_edit_cancel))
            }
        },
    )
}

@Composable
private fun EditCover(
    state: WorkEditState,
    onPickCover: () -> Unit,
    onResetCover: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(TachiTokens.ListHorizontalMargin)) {
        CoverImage(
            model = state.coverModel,
            contentDescription = stringResource(R.string.entry_edit_cover),
            modifier = Modifier.size(width = 80.dp, height = 120.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(TachiTokens.GridGap)) {
            OutlinedButton(onClick = onPickCover) {
                Text(stringResource(R.string.entry_edit_change_cover))
            }

            OutlinedButton(onClick = onResetCover, enabled = state.isCoverResettable) {
                Text(stringResource(R.string.entry_edit_reset_cover))
            }

            state.coverProblem?.let { problem ->
                Text(
                    text = stringResource(problem.message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun EditTextFields(
    fields: WorkEditFields,
    source: WorkEditFields,
    onChange: (WorkEditFields) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(TachiTokens.GridGap)) {
    EditField(
        value = fields.title,
        label = R.string.entry_edit_title,
        hint = source.title,
        onChange = { onChange(fields.copy(title = it)) },
    )
    EditField(
        value = fields.author,
        label = R.string.entry_edit_author,
        hint = source.author,
        onChange = { onChange(fields.copy(author = it)) },
    )
    EditField(
        value = fields.artist,
        label = R.string.entry_edit_artist,
        hint = source.artist,
        onChange = { onChange(fields.copy(artist = it)) },
    )
    OutlinedTextField(
        value = fields.description,
        onValueChange = { onChange(fields.copy(description = it)) },
        label = { Text(stringResource(R.string.entry_edit_description)) },
        placeholder = source.description.takeIf(String::isNotEmpty)?.let { hint -> { Text(hint, maxLines = 2) } },
        minLines = DESCRIPTION_MIN_LINES,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun EditField(
    value: String,
    label: Int,
    hint: String,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        placeholder = hint.takeIf(String::isNotEmpty)?.let { text -> { Text(text, maxLines = 1) } },
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions.Default,
        modifier = Modifier.fillMaxWidth(),
    )
}

private val CoverProblem.message: Int
    get() =
        when (this) {
            CoverProblem.TOO_LARGE -> R.string.entry_edit_cover_too_large
            CoverProblem.UNREADABLE -> R.string.entry_edit_cover_unreadable
        }
