package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.animateBounds
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAssistChip
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiInputChip
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.focusOnOpen
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiFadeIn
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.WorkEditFields

/** These fields with the tags in [typed], split by commas, added after the others; a repeated one is left out. */
internal fun WorkEditFields.withTags(typed: String): WorkEditFields {
    val added = typed.split(',').map(String::trim).filter(String::isNotEmpty)

    return if (added.isEmpty()) this else copy(genres = (genres + added).distinctBy { it.lowercase() })
}

/**
 * J2K's tags in one card: each one removable, those the source does not have highlighted, then the source's own that
 * were left out. "Add" opens the field that takes several split by commas; a tag still being typed is saved too, as J2K
 * does.
 */
@Composable
internal fun TagsRow(
    form: WorkEditForm,
    source: WorkEditFields,
) {
    val tags = form.genres
    val unused = source.genres.filter { genre -> tags.none { it.equals(genre, ignoreCase = true) } }
    // What was being typed is kept, so the field comes back with it.
    var isAdding by rememberSaveable { mutableStateOf(form.tag.text.isNotEmpty()) }

    Column(
        modifier =
            Modifier
                .tachiCard()
                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
                .padding(start = scaled(16.dp), end = scaled(4.dp), bottom = scaled(8.dp)),
    ) {
        TagsHeading(
            onReset = { form.genres = source.genres }.takeIf { tags != source.genres },
        )
        LookaheadScope {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(scaled(8.dp))) {
                tags.forEachIndexed { index, tag ->
                    key(tag) {
                        TagSlot {
                            TagChip(
                                tag = tag,
                                isCustom = source.genres.none { it.equals(tag, ignoreCase = true) },
                                place = TagPlace(index = index, lastIndex = tags.lastIndex),
                                onMove = { to -> form.genres = (tags - tag).toMutableList().apply { add(to, tag) } },
                                onRemove = { form.genres = tags - tag },
                            )
                        }
                    }
                }

                unused.forEach { tag ->
                    key(tag) {
                        TagSlot { UnusedTagChip(tag = tag, onAdd = { form.genres = tags + tag }) }
                    }
                }

                if (!isAdding) TagSlot { AddTagChip(onClick = { isAdding = true }) }
            }
        }

        if (isAdding) TagField(form = form)
    }
}

// A chip fades in where it arrives, and the others slide to the room it makes or leaves.
@Composable
private fun LookaheadScope.TagSlot(chip: @Composable () -> Unit) {
    val motion = if (LocalReduceMotion.current) Modifier else Modifier.animateBounds(this)

    Box(modifier = motion.tachiFadeIn(Unit)) { chip() }
}

@Composable
private fun AddTagChip(onClick: () -> Unit) {
    TachiAssistChip(
        onClick = onClick,
        label = { Text(stringResource(R.string.entry_edit_add_tag)) },
        leadingIcon = {
            Icon(
                Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
    )
}

@Composable
private fun TagsHeading(onReset: (() -> Unit)?) {
    val name = stringResource(R.string.entry_edit_tags)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(vertical = scaled(6.dp)).semantics { heading() },
        )

        if (onReset != null) ResetButton(name = name, onClick = onReset)
    }
}

@Composable
private fun TagField(form: WorkEditForm) {
    Row(modifier = Modifier.tachiFadeIn(Unit), verticalAlignment = Alignment.CenterVertically) {
        LabeledTextField(
            state = form.tag,
            label = stringResource(R.string.entry_edit_add_tag),
            onDone = { form.addTypedTags() },
            modifier = Modifier.weight(1f).padding(vertical = scaled(6.dp)).focusOnOpen(),
        )

        TachiTooltip(label = stringResource(R.string.entry_edit_add_tag)) {
            TachiIconButton(onClick = form::addTypedTags, enabled = form.tag.text.isNotBlank()) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.entry_edit_add_tag))
            }
        }
    }
}

internal const val REMOVE_TAG_TAG = "remove_tag_"

private val CrossTarget = 28.dp

// Where a tag sits among the work's, which decides the moves its menu offers.
private data class TagPlace(
    val index: Int,
    val lastIndex: Int,
)

// The label opens the moves and the cross removes. A screen reader finds the removal in the menu.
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
                RemoveCross(tag = tag, onRemove = onRemove)
            },
        )
        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            TachiMenuAction(
                label = stringResource(R.string.entry_edit_tag_first),
                icon = rememberVectorPainter(Icons.Filled.KeyboardArrowUp),
                isEnabled = place.index > 0,
                onClick = { move(0) },
            )
            TachiMenuAction(
                label = stringResource(R.string.entry_edit_tag_earlier),
                icon = rememberVectorPainter(Icons.AutoMirrored.Filled.KeyboardArrowLeft),
                isEnabled = place.index > 0,
                onClick = { move(place.index - 1) },
            )
            TachiMenuAction(
                label = stringResource(R.string.entry_edit_tag_later),
                icon = rememberVectorPainter(Icons.AutoMirrored.Filled.KeyboardArrowRight),
                isEnabled = place.index < place.lastIndex,
                onClick = { move(place.index + 1) },
            )
            TachiMenuDivider()
            TachiMenuAction(
                label = stringResource(R.string.entry_edit_remove_genre, tag),
                icon = painterResource(R.drawable.ic_delete_24dp),
                isDestructive = true,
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

@Composable
private fun RemoveCross(
    tag: String,
    onRemove: () -> Unit,
) {
    val configuration = LocalViewConfiguration.current
    // The usual 48dp around a target would take the taps meant for the label of a short tag.
    val exact =
        remember(configuration) {
            object : ViewConfiguration by configuration {
                override val minimumTouchTargetSize = DpSize.Zero
            }
        }

    CompositionLocalProvider(LocalViewConfiguration provides exact) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .size(CrossTarget)
                    .clearAndSetSemantics { testTag = REMOVE_TAG_TAG + tag },
        ) {
            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(InputChipDefaults.IconSize))
        }
    }
}
