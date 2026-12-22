package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryCompareField
import eu.kanade.tachiyomi.feature.manga.state.EntryCompareRow
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields
import eu.kanade.tachiyomi.feature.manga.state.comparedTo
import eu.kanade.tachiyomi.feature.manga.state.filledFrom
import eu.kanade.tachiyomi.feature.manga.state.taking

private const val VALUE_LINES = 3

/** J2K's `TrackerCompareDialog`: for each detail that differs, keep the editor's value or take one service's. */
@Composable
internal fun EditWorkCompareDialog(
    lookup: EntryLookup,
    current: WorkEditFields,
    onApply: (WorkEditFields) -> Unit,
    onDismiss: () -> Unit,
) {
    val rows = remember(lookup, current) { lookup.comparedTo(current) }
    var chosen by rememberSaveable(stateSaver = WorkEditFieldsSaver) { mutableStateOf(current) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.entry_edit_compare_title)) },
        text = {
            if (rows.isEmpty()) {
                Text(stringResource(R.string.entry_edit_compare_none))
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        lookup.offers.forEach { offer ->
                            SuggestionChip(
                                onClick = { chosen = current.filledFrom(offer.fields) },
                                label = { Text(stringResource(R.string.entry_edit_compare_all, offer.service)) },
                            )
                        }
                    }

                    rows.forEach { row ->
                        CompareRow(row = row, current = current, chosen = chosen, onChoose = { chosen = it })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(chosen) }, enabled = chosen != current) {
                Text(stringResource(R.string.entry_edit_compare_apply))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.entry_edit_cancel)) } },
    )
}

@Composable
private fun CompareRow(
    row: EntryCompareRow,
    current: WorkEditFields,
    chosen: WorkEditFields,
    onChoose: (WorkEditFields) -> Unit,
) {
    val kept = valueText(current, row.field)
    val shown = valueText(chosen, row.field)

    Column(modifier = Modifier.selectableGroup()) {
        Text(
            text = stringResource(row.field.label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        CompareOption(
            name = stringResource(R.string.entry_edit_compare_current),
            value = kept,
            isSelected = shown == kept,
            onClick = { onChoose(chosen.copying(field = row.field, from = current)) },
        )
        // Services that say the same are one option.
        row.offers.groupBy { offer -> valueText(current.taking(row.field, offer.fields), row.field) }.forEach { group ->
            CompareOption(
                name = group.value.joinToString(", ") { offer -> offer.service },
                value = group.key,
                isSelected = shown == group.key,
                onClick = { onChoose(chosen.taking(row.field, group.value.first().fields)) },
            )
        }
    }
}

@Composable
private fun CompareOption(
    name: String,
    value: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Column {
            Text(text = name, style = MaterialTheme.typography.labelMedium)

            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = VALUE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun WorkEditFields.copying(
    field: EntryCompareField,
    from: WorkEditFields,
): WorkEditFields =
    when (field) {
        EntryCompareField.TITLE -> copy(title = from.title)
        EntryCompareField.AUTHOR -> copy(author = from.author)
        EntryCompareField.ARTIST -> copy(artist = from.artist)
        EntryCompareField.DESCRIPTION -> copy(description = from.description)
        EntryCompareField.STATUS -> copy(status = from.status)
        EntryCompareField.TAGS -> copy(genres = from.genres)
    }

@Composable
@ReadOnlyComposable
private fun valueText(
    fields: WorkEditFields,
    field: EntryCompareField,
): String =
    when (field) {
        EntryCompareField.TITLE -> fields.title
        EntryCompareField.AUTHOR -> fields.author
        EntryCompareField.ARTIST -> fields.artist
        EntryCompareField.DESCRIPTION -> fields.description
        EntryCompareField.STATUS -> stringResource(statusOf(fields.status).label)
        EntryCompareField.TAGS -> fields.genres.joinToString(", ")
    }

internal fun statusOf(stored: Int): PublicationStatus =
    PublicationStatus.entries.getOrNull(stored) ?: PublicationStatus.UNKNOWN

private val EntryCompareField.label: Int
    get() =
        when (this) {
            EntryCompareField.TITLE -> R.string.entry_edit_title
            EntryCompareField.AUTHOR -> R.string.entry_edit_author
            EntryCompareField.ARTIST -> R.string.entry_edit_artist
            EntryCompareField.DESCRIPTION -> R.string.entry_edit_description
            EntryCompareField.STATUS -> R.string.entry_edit_status
            EntryCompareField.TAGS -> R.string.entry_edit_tags
        }
