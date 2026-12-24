package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.ColorSwatch
import eu.kanade.tachiyomi.feature.reader.novel.screens.rememberCopy
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelHighlightDraft

private const val PASSAGE_LINES = 3

/**
 * The editor of a highlight or of a new one with a note: its passage, the four colors and the note. [onDelete] is
 * null for a highlight that is not saved yet.
 */
@Composable
internal fun NovelHighlightEditor(
    draft: NovelHighlightDraft,
    onSave: (NovelHighlightColor, String?) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var color by rememberSaveable(draft) { mutableStateOf(draft.color) }
    var note by rememberSaveable(draft) { mutableStateOf(draft.note.orEmpty()) }
    val spacing = LocalTachiSpacing.current
    val copy = rememberCopy()

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.novel_reader_edit_highlight)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                // J2K's sheet copies the passage from here too.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = draft.passage,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        maxLines = PASSAGE_LINES,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TachiTooltip(label = stringResource(R.string.novel_reader_copy)) {
                        TachiIconButton(onClick = { copy(draft.passage) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_novel_copy_24dp),
                                contentDescription = stringResource(R.string.novel_reader_copy),
                            )
                        }
                    }
                }

                Row {
                    NovelHighlightColor.entries.forEach { option ->
                        ColorSwatch(color = option, isSelected = option == color, onClick = { color = option })
                    }
                }

                TachiTextField(
                    value = note,
                    onValueChange = { text -> note = text },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(R.string.novel_reader_note)) },
                )
            }
        },
        confirmButton = {
            TachiTextButton(onClick = { onSave(color, note) }) {
                Text(text = stringResource(R.string.novel_reader_save))
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TachiTextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.novel_reader_delete_highlight),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                TachiTextButton(onClick = onDismiss) { Text(text = stringResource(R.string.novel_reader_cancel)) }
            }
        },
    )
}
