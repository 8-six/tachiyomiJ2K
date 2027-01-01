// The field of the edit sheet is a form's, drawn as J2K's, and not a search.
@file:Suppress("ktlint:tachi:raw-component")

package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceDialog
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.feature.manga.R

private const val DESCRIPTION_MAX_LINES = 8
private const val NOTE_MAX_LINES = 3

/** A text as a row of a card: its name over what is typed. One that differs from the source can go back to it. */
@Composable
internal fun EditTextRow(
    state: TextFieldState,
    source: String,
    label: Int,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val name = stringResource(label)
    val isEdited = !state.text.contentEquals(source)

    EditRow(
        note =
            source.takeIf { isEdited && it.isNotBlank() }?.let { stringResource(R.string.entry_edit_original, it) },
        modifier = modifier,
        trailing =
            if (isEdited) {
                { ResetButton(name = name, onClick = { state.setTextAndPlaceCursorAtEnd(source) }) }
            } else {
                null
            },
    ) {
        LabeledTextField(
            state = state,
            label = name,
            maxLines = maxLines,
            placeholder = stringResource(R.string.entry_edit_empty),
            isProse = label == R.string.entry_edit_description,
        )
    }
}

/** The description keeps a few lines in sight and scrolls after them. */
@Composable
internal fun DescriptionRow(
    state: TextFieldState,
    source: String,
) = EditTextRow(
    state = state,
    source = source,
    label = R.string.entry_edit_description,
    maxLines = DESCRIPTION_MAX_LINES,
)

/** What a [ChoiceRow] offers: [source] is the source's choice, and [note] goes after what is picked. */
@Immutable
internal data class RowChoice(
    val labels: List<String>,
    val selected: Int,
    val source: Int? = null,
    val note: String? = null,
)

/**
 * A choice as a row of the card, drawn as the texts beside it: its name, what is picked and, when that is not the
 * source's, the original.
 */
@Composable
internal fun ChoiceRow(
    name: String,
    choice: RowChoice,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val original = choice.source?.takeIf { it != choice.selected }

    EditRow(
        note = original?.let { stringResource(R.string.entry_edit_original, choice.labels[it]) },
        modifier = modifier.clickable(role = Role.DropdownList) { isOpen = true },
        trailing = {
            if (original == null) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = scaled(12.dp)),
                )
            } else {
                ResetButton(name = name, onClick = { onSelect(original) })
            }
        },
    ) {
        Column {
            FieldLabel(text = name, isActive = false)
            Text(
                text = listOfNotNull(choice.labels[choice.selected], choice.note).joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }

    if (isOpen) {
        TachiChoiceDialog(
            title = name,
            options = choice.labels,
            selected = choice.selected,
            onSelect = { index ->
                isOpen = false
                onSelect(index)
            },
            onDismiss = { isOpen = false },
        )
    }
}

@Composable
private fun EditRow(
    note: String?,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .tachiCard()
                .then(modifier)
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(start = scaled(16.dp), end = scaled(8.dp), top = scaled(6.dp), bottom = scaled(6.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box { content() }

            note?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = NOTE_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        trailing?.invoke()
    }
}

/**
 * A field without a border, for a card. Empty and at rest it says [placeholder] under its name, or only its name where
 * the text goes when it has none.
 */
@Suppress("LongParameterList") // The text, its two labels, its size and what the keyboard does.
@Composable
internal fun LabeledTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    placeholder: String? = null,
    isProse: Boolean = false,
    onDone: KeyboardActionHandler? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge

    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        textStyle = style.copy(color = colors.onSurface),
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                // The keyboard must not change a name or a tag into a word it knows.
                autoCorrectEnabled = isProse,
                imeAction = if (onDone == null) ImeAction.Default else ImeAction.Done,
            ),
        onKeyboardAction = onDone,
        lineLimits =
            if (maxLines == 1) {
                TextFieldLineLimits.SingleLine
            } else {
                TextFieldLineLimits.MultiLine(maxHeightInLines = maxLines)
            },
        interactionSource = interactions,
        cursorBrush = SolidColor(colors.primary),
        decorator = { field ->
            val isResting = state.text.isEmpty() && !isFocused

            // The field itself stays in place, or it would lose the focus it is about to get.
            Column {
                if (!isResting || placeholder != null) FieldLabel(text = label, isActive = isFocused)
                Box {
                    field()

                    if (isResting) Text(text = placeholder ?: label, style = style, color = colors.onSurfaceVariant)
                }
            }
        },
    )
}

@Composable
private fun FieldLabel(
    text: String,
    isActive: Boolean,
) {
    val colors = MaterialTheme.colorScheme

    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (isActive) colors.primary else colors.onSurfaceVariant,
    )
}

@Composable
internal fun ResetButton(
    name: String,
    onClick: () -> Unit,
) {
    TachiTooltip(label = stringResource(R.string.entry_edit_reset_field, name)) {
        TachiIconButton(onClick = onClick) {
            Icon(
                painter = painterResource(R.drawable.ic_history_24dp),
                contentDescription = stringResource(R.string.entry_edit_reset_field, name),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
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
