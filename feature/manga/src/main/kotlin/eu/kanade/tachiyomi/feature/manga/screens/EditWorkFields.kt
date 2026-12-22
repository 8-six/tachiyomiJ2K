package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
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

/** Keeps the dialog's typed values across rotation; the genres follow the five text fields. */
internal val WorkEditFieldsSaver =
    listSaver<WorkEditFields, String>(
        save = { fields ->
            listOf(fields.title, fields.author, fields.artist, fields.description, fields.status.toString()) +
                fields.genres
        },
        restore = { saved ->
            WorkEditFields(
                title = saved[0],
                author = saved[1],
                artist = saved[2],
                description = saved[3],
                status = saved[4].toInt(),
                genres = saved.drop(SAVED_TEXT_FIELDS),
            )
        },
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

    ExposedDropdownMenuBox(expanded = isExpanded, onExpandedChange = { isExpanded = it }) {
        CompactTextField(
            value = stringResource(statusOf(status).label),
            onValueChange = {},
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
    fields: WorkEditFields,
    source: WorkEditFields,
    onChange: (WorkEditFields) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    EditField(
        value = fields.title,
        source = source.title,
        label = R.string.entry_edit_title,
        onChange = { onChange(fields.copy(title = it)) },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EditField(
            value = fields.author,
            source = source.author,
            label = R.string.entry_edit_author,
            onChange = { onChange(fields.copy(author = it)) },
            modifier = Modifier.weight(1f),
        )
        EditField(
            value = fields.artist,
            source = source.artist,
            label = R.string.entry_edit_artist,
            onChange = { onChange(fields.copy(artist = it)) },
            modifier = Modifier.weight(1f),
        )
    }

    EditField(
        value = fields.description,
        source = source.description,
        label = R.string.entry_edit_description,
        onChange = { onChange(fields.copy(description = it)) },
        minLines = DESCRIPTION_MIN_LINES,
    )
}

// A field that differs from the source says what the source has and offers to go back to it.
@Suppress("LongParameterList") // The field's value, its source, label and layout.
@Composable
private fun EditField(
    value: String,
    source: String,
    label: Int,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
) {
    val name = stringResource(label)
    val isEdited = value != source

    CompactTextField(
        value = value,
        onValueChange = onChange,
        label = name,
        minLines = minLines,
        maxLines = if (minLines == 1) 1 else DESCRIPTION_MAX_LINES,
        trailingIcon =
            if (isEdited) {
                { ResetButton(name = name, onClick = { onChange(source) }) }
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
