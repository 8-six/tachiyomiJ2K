package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields

/** These fields with the tags in [typed], split by commas, added after the others; a repeated one is left out. */
internal fun WorkEditFields.withTags(typed: String): WorkEditFields {
    val added = typed.split(',').map(String::trim).filter(String::isNotEmpty)

    return if (added.isEmpty()) this else copy(genres = (genres + added).distinctBy { it.lowercase() })
}

/**
 * J2K's tags: each one removable, those the source does not have highlighted, a field that takes several split by
 * commas, and the source tags left out. A tag still being typed is saved too, as J2K does.
 */
@Composable
internal fun TagsCard(
    form: WorkEditForm,
    source: WorkEditFields,
) {
    val tags = form.genres
    val unused = source.genres.filter { genre -> tags.none { it.equals(genre, ignoreCase = true) } }
    val name = stringResource(R.string.entry_edit_tags)

    EditCard(
        title = name,
        actions = {
            if (tags != source.genres) {
                ResetButton(name = name, onClick = { form.genres = source.genres })
            }
        },
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tags.forEach { tag ->
                TagChip(
                    tag = tag,
                    isCustom = source.genres.none { it.equals(tag, ignoreCase = true) },
                    onRemove = { form.genres = tags - tag },
                )
            }
        }

        CompactTextField(
            state = form.tag,
            label = stringResource(R.string.entry_edit_add_tag),
            trailingIcon = {
                IconButton(onClick = form::addTypedTags, enabled = form.tag.text.isNotBlank()) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.entry_edit_add_tag))
                }
            },
            supportingText = { Text(stringResource(R.string.entry_edit_tags_hint)) },
            keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            onKeyboardAction = { form.addTypedTags() },
        )

        if (unused.isNotEmpty()) {
            Text(text = stringResource(R.string.entry_edit_unused_tags), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                unused.forEach { tag ->
                    UnusedTagChip(tag = tag, onAdd = { form.genres = tags + tag })
                }
            }
        }
    }
}

@Composable
private fun TagChip(
    tag: String,
    isCustom: Boolean,
    onRemove: () -> Unit,
) {
    InputChip(
        selected = isCustom,
        onClick = onRemove,
        label = { Text(tag) },
        trailingIcon = {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(R.string.entry_edit_remove_genre, tag),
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
    AssistChip(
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
