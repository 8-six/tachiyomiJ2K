package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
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
internal fun GenresField(
    fields: WorkEditFields,
    source: WorkEditFields,
    onChange: (WorkEditFields) -> Unit,
) {
    val genres = fields.genres
    val onGenresChange = { list: List<String> -> onChange(fields.copy(genres = list)) }
    var typed by rememberSaveable { mutableStateOf("") }
    val add = {
        val genre = typed.trim()
        val isNew = genre.isNotEmpty() && genres.none { it.equals(genre, ignoreCase = true) }

        if (isNew) onGenresChange(genres + genre)
        typed = ""
    }

    Column(verticalArrangement = Arrangement.spacedBy(TachiTokens.Spacing)) {
        Text(
            text = stringResource(R.string.entry_edit_genres),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TachiTokens.GridGap)) {
            genres.forEach { genre -> GenreChip(genre = genre, onRemove = { onGenresChange(genres - genre) }) }
        }

        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            label = { Text(stringResource(R.string.entry_edit_add_genre)) },
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = add, enabled = typed.isNotBlank()) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.entry_edit_add_genre))
                }
            },
            keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add() }),
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = { onGenresChange(source.genres) }) {
            Text(stringResource(R.string.entry_edit_reset_genres))
        }
    }
}

@Composable
private fun GenreChip(
    genre: String,
    onRemove: () -> Unit,
) {
    val removeLabel = stringResource(R.string.entry_edit_remove_genre, genre)

    InputChip(
        selected = false,
        onClick = onRemove,
        label = { Text(genre) },
        trailingIcon = {
            Icon(
                Icons.Filled.Close,
                contentDescription = removeLabel,
                modifier = Modifier.size(InputChipDefaults.IconSize),
            )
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
