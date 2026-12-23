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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.feature.manga.R

private const val DESCRIPTION_MAX_LINES = 8
private const val ORIGINAL_MAX_LINES = 2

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
        original = source.takeIf { isEdited && source.isNotBlank() },
        modifier = modifier,
        trailing =
            if (isEdited) {
                { ResetButton(name = name, onClick = { state.setTextAndPlaceCursorAtEnd(source) }) }
            } else {
                null
            },
    ) {
        LabeledTextField(state = state, label = name, maxLines = maxLines)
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

@Composable
internal fun StatusRow(
    status: Int,
    source: Int,
    onSelect: (Int) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val name = stringResource(R.string.entry_edit_status)

    EditRow(
        original = if (status == source) null else stringResource(statusOf(source).label),
        modifier = Modifier.clickable(role = Role.DropdownList) { isOpen = true },
        trailing = {
            if (status != source) ResetButton(name = name, onClick = { onSelect(source) })
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        },
    ) {
        Column {
            FieldLabel(text = name, isActive = isOpen)
            Text(text = stringResource(statusOf(status).label), style = MaterialTheme.typography.bodyLarge)
        }

        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            PublicationStatus.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        isOpen = false
                        onSelect(option.ordinal)
                    },
                    trailingIcon =
                        if (option.ordinal == status) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        },
                )
            }
        }
    }
}

@Composable
private fun EditRow(
    original: String?,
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
            modifier = Modifier.weight(1f).padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box { content() }

            original?.let { text ->
                Text(
                    text = stringResource(R.string.entry_edit_original, text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = ORIGINAL_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        trailing?.invoke()
    }
}

/** A field without a border, for a card. Empty and at rest, its name stands where the text goes. */
@Composable
internal fun LabeledTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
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
                if (!isResting) FieldLabel(text = label, isActive = isFocused)
                Box {
                    field()

                    if (isResting) Text(text = label, style = style, color = colors.onSurfaceVariant)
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
        style = MaterialTheme.typography.labelSmall,
        color = if (isActive) colors.primary else colors.onSurfaceVariant,
    )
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
            tint = MaterialTheme.colorScheme.primary,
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
