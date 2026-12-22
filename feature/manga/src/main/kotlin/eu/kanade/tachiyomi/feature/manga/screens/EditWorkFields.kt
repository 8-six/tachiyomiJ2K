package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields

/** Keeps the compare dialog's picks across rotation. */
internal val WorkEditFieldsSaver =
    listSaver<WorkEditFields, String>(save = { fields -> fields.toSaved() }, restore = ::workEditFieldsOf)

/** These fields as one list a Bundle can hold; the genres follow the five text fields. */
internal fun WorkEditFields.toSaved(): List<String> =
    listOf(title, author, artist, description, status.toString()) + genres

/** The fields [toSaved] wrote. */
internal fun workEditFieldsOf(saved: List<String>): WorkEditFields =
    WorkEditFields(
        title = saved[0],
        author = saved[1],
        artist = saved[2],
        description = saved[3],
        status = saved[4].toInt(),
        genres = saved.drop(SAVED_TEXT_FIELDS),
    )

private const val SAVED_TEXT_FIELDS = 5
private const val DESCRIPTION_MIN_LINES = 3
private const val DESCRIPTION_MAX_LINES = 8
private const val ORIGINAL_MAX_LINES = 2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusField(
    status: Int,
    source: Int,
    onSelect: (Int) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val name = stringResource(R.string.entry_edit_status)
    val shown = stringResource(statusOf(status).label)
    val field = remember(shown) { TextFieldState(shown) }

    ExposedDropdownMenuBox(expanded = isExpanded, onExpandedChange = { isExpanded = it }) {
        CompactTextField(
            state = field,
            isReadOnly = true,
            label = name,
            trailingIcon = {
                Row {
                    if (status != source) ResetButton(name = name, onClick = { onSelect(source) })
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded, modifier = Modifier.padding(12.dp))
                }
            },
            supportingText = originalText(stringResource(statusOf(source).label).takeIf { status != source }),
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            PublicationStatus.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        onSelect(option.ordinal)
                        isExpanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
internal fun EditTextFields(
    form: WorkEditForm,
    source: WorkEditFields,
) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    EditField(state = form.title, source = source.title, label = R.string.entry_edit_title)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EditField(
            state = form.author,
            source = source.author,
            label = R.string.entry_edit_author,
            modifier = Modifier.weight(1f),
        )
        EditField(
            state = form.artist,
            source = source.artist,
            label = R.string.entry_edit_artist,
            modifier = Modifier.weight(1f),
        )
    }

    EditField(
        state = form.description,
        source = source.description,
        label = R.string.entry_edit_description,
        lineLimits =
            TextFieldLineLimits.MultiLine(
                minHeightInLines = DESCRIPTION_MIN_LINES,
                maxHeightInLines = DESCRIPTION_MAX_LINES,
            ),
    )
}

// A field that differs from the source says what the source has and offers to go back to it.
@Composable
private fun EditField(
    state: TextFieldState,
    source: String,
    label: Int,
    modifier: Modifier = Modifier,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
) {
    val name = stringResource(label)
    val isEdited = !state.text.contentEquals(source)

    CompactTextField(
        state = state,
        label = name,
        lineLimits = lineLimits,
        trailingIcon =
            if (isEdited) {
                { ResetButton(name = name, onClick = { state.setTextAndPlaceCursorAtEnd(source) }) }
            } else {
                null
            },
        supportingText = originalText(source.takeIf { isEdited && source.isNotBlank() }),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier,
    )
}

private fun originalText(source: String?): (@Composable () -> Unit)? =
    source?.let { original ->
        {
            Text(
                text = stringResource(R.string.entry_edit_original, original),
                maxLines = ORIGINAL_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

@Composable
internal fun ResetButton(
    name: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_history_24dp),
            contentDescription = stringResource(R.string.entry_edit_reset_field, name),
            modifier = Modifier.size(20.dp),
        )
    }
}

internal val PublicationStatus.label: Int
    get() =
        when (this) {
            PublicationStatus.UNKNOWN -> R.string.entry_status_unknown
            PublicationStatus.ONGOING -> R.string.entry_status_ongoing
            PublicationStatus.COMPLETED -> R.string.entry_status_completed
            PublicationStatus.LICENSED -> R.string.entry_status_licensed
            PublicationStatus.PUBLISHING_FINISHED -> R.string.entry_status_publishing_finished
            PublicationStatus.CANCELLED -> R.string.entry_status_cancelled
            PublicationStatus.ON_HIATUS -> R.string.entry_status_on_hiatus
        }
