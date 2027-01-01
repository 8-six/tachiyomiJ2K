package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiAssistChip
import eu.kanade.tachiyomi.core.ui.components.TachiInputChip
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryBulkPick
import eu.kanade.tachiyomi.feature.library.state.LibraryBulkTag

private val TagFieldMinWidth = 160.dp

/** J2K's status spinner of the bulk edit: unchanged, each status, or back to the source's. */
@Composable
internal fun LibraryBulkStatusField(
    pick: LibraryBulkPick<Int>,
    onPick: (LibraryBulkPick<Int>) -> Unit,
) {
    PickField(label = R.string.library_edit_status, value = statusPickLabel(pick)) { close ->
        PickItem(label = R.string.library_edit_unchanged, isPicked = pick == LibraryBulkPick.Unchanged) {
            close()
            onPick(LibraryBulkPick.Unchanged)
        }

        PublicationStatus.entries.forEach { status ->
            PickItem(
                label = publicationStatusName(status),
                isPicked = pick == LibraryBulkPick.Value(status.ordinal),
            ) {
                close()
                onPick(LibraryBulkPick.Value(status.ordinal))
            }
        }

        PickItem(label = R.string.library_edit_source_default, isPicked = pick == LibraryBulkPick.Source) {
            close()
            onPick(LibraryBulkPick.Source)
        }
    }
}

/** J2K's series type spinner of the bulk edit: unchanged, each type, or back to the source's. */
@Composable
internal fun LibraryBulkSeriesTypeField(
    pick: LibraryBulkPick<SeriesType>,
    onPick: (LibraryBulkPick<SeriesType>) -> Unit,
) {
    val value =
        when (pick) {
            LibraryBulkPick.Unchanged -> stringResource(R.string.library_edit_unchanged)
            LibraryBulkPick.Source -> stringResource(R.string.library_edit_source_default)
            is LibraryBulkPick.Value -> stringResource(seriesTypeLabel(pick.value))
        }

    PickField(label = R.string.library_edit_series_type, value = value) { close ->
        PickItem(label = R.string.library_edit_unchanged, isPicked = pick == LibraryBulkPick.Unchanged) {
            close()
            onPick(LibraryBulkPick.Unchanged)
        }

        SeriesType.entries.forEach { type ->
            PickItem(label = seriesTypeLabel(type), isPicked = pick == LibraryBulkPick.Value(type)) {
                close()
                onPick(LibraryBulkPick.Value(type))
            }
        }

        PickItem(label = R.string.library_edit_source_default, isPicked = pick == LibraryBulkPick.Source) {
            close()
            onPick(LibraryBulkPick.Source)
        }
    }
}

/** A shared tag; the close icon takes it off every picked work, and tags the user added show tinted. */
@Composable
internal fun LibraryBulkTagChip(
    tag: LibraryBulkTag,
    onRemove: () -> Unit,
) {
    TachiInputChip(
        selected = tag.isCustom,
        onClick = onRemove,
        label = { Text(tag.name) },
        trailingIcon = {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(R.string.library_edit_remove_tag, tag.name),
                modifier = Modifier.size(InputChipDefaults.IconSize),
            )
        },
    )
}

/** J2K's "Add tag" chip, which turns into a field; commas split several tags and Done adds them. */
@Composable
internal fun LibraryAddTagChip(
    text: String,
    onTextChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    var isTyping by rememberSaveable { mutableStateOf(false) }

    if (isTyping) {
        val focus = remember { FocusRequester() }

        TachiTextField(
            value = text,
            onValueChange = onTextChange,
            placeholder = { Text(stringResource(R.string.library_edit_add_tag)) },
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions =
                KeyboardActions(
                    onDone = {
                        onDone()
                        isTyping = false
                    },
                ),
            modifier = Modifier.widthIn(min = TagFieldMinWidth).focusRequester(focus),
        )
        DisposableEffect(focus) {
            focus.requestFocus()
            onDispose {}
        }
    } else {
        TachiAssistChip(
            onClick = { isTyping = true },
            label = { Text(stringResource(R.string.library_edit_add_tag)) },
            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickField(
    @StringRes label: Int,
    value: String,
    options: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = isExpanded, onExpandedChange = { expanded -> isExpanded = expanded }) {
        TachiTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            shape = MaterialTheme.shapes.large,
        ) {
            options { isExpanded = false }
        }
    }
}

@Composable
private fun PickItem(
    @StringRes label: Int,
    isPicked: Boolean,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(label)) },
        onClick = onClick,
        isSelected = isPicked,
        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
    )
}

@Composable
private fun statusPickLabel(pick: LibraryBulkPick<Int>): String =
    when (pick) {
        LibraryBulkPick.Unchanged -> {
            stringResource(R.string.library_edit_unchanged)
        }

        LibraryBulkPick.Source -> {
            stringResource(R.string.library_edit_source_default)
        }

        is LibraryBulkPick.Value -> {
            val status = PublicationStatus.entries.getOrElse(pick.value) { PublicationStatus.UNKNOWN }

            stringResource(publicationStatusName(status))
        }
    }
