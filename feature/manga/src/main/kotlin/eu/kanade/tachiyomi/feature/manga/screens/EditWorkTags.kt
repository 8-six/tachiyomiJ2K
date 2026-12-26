package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAssistChip
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiInputChip
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields

/** These fields with the tags in [typed], split by commas, added after the others; a repeated one is left out. */
internal fun WorkEditFields.withTags(typed: String): WorkEditFields {
    val added = typed.split(',').map(String::trim).filter(String::isNotEmpty)

    return if (added.isEmpty()) this else copy(genres = (genres + added).distinctBy { it.lowercase() })
}

/**
 * J2K's tags in one card: each one removable, those the source does not have highlighted, then the source's own that
 * were left out, and the field that takes several split by commas. A tag still being typed is saved too, as J2K does.
 */
@Composable
internal fun TagsRow(
    form: WorkEditForm,
    source: WorkEditFields,
) {
    val tags = form.genres
    val unused = source.genres.filter { genre -> tags.none { it.equals(genre, ignoreCase = true) } }

    Column(modifier = Modifier.tachiCard().padding(start = scaled(16.dp), end = scaled(4.dp), bottom = scaled(4.dp))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LabeledTextField(
                state = form.tag,
                label = stringResource(R.string.entry_edit_add_tag),
                onDone = { form.addTypedTags() },
                modifier = Modifier.weight(1f).padding(vertical = scaled(6.dp)),
            )

            if (tags != source.genres) {
                ResetButton(
                    name = stringResource(R.string.entry_edit_tags),
                    onClick = { form.genres = source.genres },
                )
            }

            TachiTooltip(label = stringResource(R.string.entry_edit_add_tag)) {
                TachiIconButton(onClick = form::addTypedTags, enabled = form.tag.text.isNotBlank()) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.entry_edit_add_tag))
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(scaled(8.dp))) {
            tags.forEachIndexed { index, tag ->
                TagChip(
                    tag = tag,
                    isCustom = source.genres.none { it.equals(tag, ignoreCase = true) },
                    place = TagPlace(index = index, lastIndex = tags.lastIndex),
                    onMove = { to -> form.genres = (tags - tag).toMutableList().apply { add(to, tag) } },
                    onRemove = { form.genres = tags - tag },
                )
            }

            unused.forEach { tag -> UnusedTagChip(tag = tag, onAdd = { form.genres = tags + tag }) }
        }
    }
}

// Where a tag sits among the work's, which decides the moves its menu offers.
private data class TagPlace(
    val index: Int,
    val lastIndex: Int,
)

// A chip is one target that opens its menu: a cross beside the label would take the taps meant for the label.
@Composable
private fun TagChip(
    tag: String,
    isCustom: Boolean,
    place: TagPlace,
    onMove: (to: Int) -> Unit,
    onRemove: () -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    val move = { to: Int ->
        isOpen = false
        onMove(to)
    }

    Box {
        TachiInputChip(
            selected = isCustom,
            onClick = { isOpen = true },
            label = { Text(tag) },
            trailingIcon = {
                Icon(
                    Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(InputChipDefaults.IconSize),
                )
            },
        )
        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            TachiMenuItem(
                text = { Text(stringResource(R.string.entry_edit_tag_first)) },
                enabled = place.index > 0,
                onClick = { move(0) },
            )
            TachiMenuItem(
                text = { Text(stringResource(R.string.entry_edit_tag_earlier)) },
                enabled = place.index > 0,
                onClick = { move(place.index - 1) },
            )
            TachiMenuItem(
                text = { Text(stringResource(R.string.entry_edit_tag_later)) },
                enabled = place.index < place.lastIndex,
                onClick = { move(place.index + 1) },
            )
            TachiMenuItem(
                text = { Text(stringResource(R.string.entry_edit_remove_genre, tag)) },
                onClick = {
                    isOpen = false
                    onRemove()
                },
            )
        }
    }
}

@Composable
private fun UnusedTagChip(
    tag: String,
    onAdd: () -> Unit,
) {
    TachiAssistChip(
        onClick = onAdd,
        label = { Text(tag) },
        leadingIcon = {
            Icon(
                Icons.Filled.Add,
                contentDescription = stringResource(R.string.entry_edit_use_tag, tag),
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
    )
}
