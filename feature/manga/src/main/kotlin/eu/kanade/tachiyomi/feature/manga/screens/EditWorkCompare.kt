package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiSuggestionChip
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryCompareField
import eu.kanade.tachiyomi.feature.manga.state.EntryCompareRow
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields
import eu.kanade.tachiyomi.feature.manga.state.comparedTo
import eu.kanade.tachiyomi.feature.manga.state.filledFrom
import eu.kanade.tachiyomi.feature.manga.state.taking
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val VALUE_LINES = 3

/** J2K's `TrackerCompareDialog`: for each detail that differs, keep the editor's value or take one service's. */
@Composable
internal fun EditWorkCompare(
    lookup: EntryLookup,
    current: WorkEditFields,
    onApply: (WorkEditFields) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = remember(lookup, current) { lookup.comparedTo(current) }
    var chosen by rememberSaveable(stateSaver = WorkEditFieldsSaver) { mutableStateOf(current) }

    BackHandler(onBack = onBack)

    Column(modifier = modifier) {
        CompareTopBar(isApplicable = chosen != current, onBack = onBack, onApply = { onApply(chosen) })

        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(top = scaled(4.dp)),
        ) {
            TakeAllChips(lookup = lookup, current = current, onChoose = { chosen = it })
            TachiCardGroups {
                rows.forEach { row ->
                    CompareRow(row = row, current = current, chosen = chosen, onChoose = { chosen = it })
                }
            }
        }
    }
}

@Composable
private fun CompareTopBar(
    isApplicable: Boolean,
    onBack: () -> Unit,
    onApply: () -> Unit,
) {
    TachiSheetHeader(
        title = stringResource(R.string.entry_edit_compare),
        edge = TachiTokens.ListHorizontalMargin,
        navigation = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.entry_edit_back),
                onClick = onBack,
            )
        },
    ) {
        // The button has no room of its own around it, as an icon has.
        TachiButton(
            text = stringResource(UiR.string.ui_apply),
            onClick = onApply,
            enabled = isApplicable,
            modifier = Modifier.padding(end = scaled(12.dp)),
        )
    }
}

@Composable
private fun TakeAllChips(
    lookup: EntryLookup,
    current: WorkEditFields,
    onChoose: (WorkEditFields) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(scaled(8.dp)),
        modifier = Modifier.padding(start = scaled(16.dp), end = scaled(16.dp), bottom = scaled(8.dp)),
    ) {
        TachiSuggestionChip(
            onClick = { onChoose(current) },
            label = { Text(stringResource(R.string.entry_edit_compare_all_current)) },
        )

        lookup.offers.forEach { offer ->
            val all = stringResource(R.string.entry_edit_compare_all, offer.service)

            TachiSuggestionChip(
                onClick = { onChoose(current.filledFrom(offer.fields)) },
                label = { Text(text = offer.service, modifier = Modifier.semantics { contentDescription = all }) },
            )
        }
    }
}

// Its options are rows of the card group around them, which clips each and rounds the ends.
@Composable
private fun CompareRow(
    row: EntryCompareRow,
    current: WorkEditFields,
    chosen: WorkEditFields,
    onChoose: (WorkEditFields) -> Unit,
) {
    val kept = valueText(current, row.field)
    val shown = valueText(chosen, row.field)

    TachiGroupTitle(title = stringResource(row.field.label))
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

@Composable
private fun CompareOption(
    name: String,
    value: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier =
            Modifier
                .tachiCard()
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(horizontal = scaled(16.dp), vertical = scaled(8.dp)),
        horizontalArrangement = Arrangement.spacedBy(scaled(16.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = value.ifBlank { stringResource(R.string.entry_edit_empty) },
                style = MaterialTheme.typography.bodyLarge,
                color = if (value.isBlank()) colors.onSurfaceVariant else colors.onSurface,
                maxLines = VALUE_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = name, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }

        TachiRadioButton(selected = isSelected)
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
