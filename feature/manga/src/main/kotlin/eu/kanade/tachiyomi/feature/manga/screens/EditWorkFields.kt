package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusField(
    status: Int,
    onSelect: (Int) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val selected = PublicationStatus.entries.getOrNull(status) ?: PublicationStatus.UNKNOWN

    ExposedDropdownMenuBox(expanded = isExpanded, onExpandedChange = { isExpanded = it }) {
        OutlinedTextField(
            value = stringResource(selected.label),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.entry_edit_status)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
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
) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    EditField(
        value = fields.title,
        source = source.title,
        label = R.string.entry_edit_title,
        onChange = { onChange(fields.copy(title = it)) },
        isOriginalShown = true,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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

// A field that differs from the source offers to go back to it.
@Suppress("LongParameterList") // The field's value, its source, label and layout.
@Composable
private fun EditField(
    value: String,
    source: String,
    label: Int,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isOriginalShown: Boolean = false,
    minLines: Int = 1,
) {
    val name = stringResource(label)

    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(name) },
        singleLine = minLines == 1,
        minLines = minLines,
        maxLines = if (minLines == 1) 1 else DESCRIPTION_MAX_LINES,
        trailingIcon =
            if (value == source) {
                null
            } else {
                {
                    IconButton(onClick = { onChange(source) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_history_24dp),
                            contentDescription = stringResource(R.string.entry_edit_reset_field, name),
                        )
                    }
                }
            },
        supportingText =
            if (isOriginalShown && source.isNotEmpty()) {
                { Text(stringResource(R.string.entry_edit_original, source)) }
            } else {
                null
            },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier.fillMaxWidth(),
    )
}

/** J2K's tags: each one removable, a field that takes several split by commas, and the source tags left out. */
@Composable
internal fun TagsField(
    fields: WorkEditFields,
    source: WorkEditFields,
    onChange: (WorkEditFields) -> Unit,
) {
    val tags = fields.genres
    val onTagsChange = { list: List<String> -> onChange(fields.copy(genres = list)) }
    var typed by rememberSaveable { mutableStateOf("") }
    val add = {
        val added =
            typed
                .split(',')
                .map(String::trim)
                .filter(String::isNotEmpty)

        onTagsChange((tags + added).distinctBy { it.lowercase() })
        typed = ""
    }

    val unused = source.genres.filter { genre -> tags.none { it.equals(genre, ignoreCase = true) } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.entry_edit_tags),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )

            if (tags != source.genres) {
                IconButton(onClick = { onTagsChange(source.genres) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_history_24dp),
                        contentDescription =
                            stringResource(R.string.entry_edit_reset_field, stringResource(R.string.entry_edit_tags)),
                    )
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tags.forEach { tag -> TagChip(tag = tag, onRemove = { onTagsChange(tags - tag) }) }
        }

        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            label = { Text(stringResource(R.string.entry_edit_add_tag)) },
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = add, enabled = typed.isNotBlank()) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.entry_edit_add_tag))
                }
            },
            supportingText = { Text(stringResource(R.string.entry_edit_tags_hint)) },
            keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add() }),
            modifier = Modifier.fillMaxWidth(),
        )

        if (unused.isNotEmpty()) {
            Text(text = stringResource(R.string.entry_edit_unused_tags), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                unused.forEach { tag -> UnusedTagChip(tag = tag, onAdd = { onTagsChange(tags + tag) }) }
            }
        }
    }
}

@Composable
private fun TagChip(
    tag: String,
    onRemove: () -> Unit,
) {
    val removeLabel = stringResource(R.string.entry_edit_remove_genre, tag)

    InputChip(
        selected = false,
        onClick = onRemove,
        label = { Text(tag) },
        trailingIcon = {
            Icon(
                Icons.Filled.Close,
                contentDescription = removeLabel,
                modifier = Modifier.size(InputChipDefaults.IconSize),
            )
        },
    )
}

@Composable
private fun UnusedTagChip(
    tag: String,
    onAdd: () -> Unit,
) {
    val addLabel = stringResource(R.string.entry_edit_use_tag, tag)

    AssistChip(
        onClick = onAdd,
        label = { Text(tag) },
        leadingIcon = {
            Icon(Icons.Filled.Add, contentDescription = addLabel, modifier = Modifier.size(AssistChipDefaults.IconSize))
        },
    )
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
