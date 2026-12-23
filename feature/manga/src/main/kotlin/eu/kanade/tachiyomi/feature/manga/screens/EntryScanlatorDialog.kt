package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.domain.chapter.ScanlatorEdit
import eu.kanade.tachiyomi.domain.library.SmartMergeMode
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryScanlators

const val ENTRY_SCANLATOR_DIALOG_TAG = "entry_scanlator_dialog"

/**
 * J2K's scanlator sheet: how the chapters of several groups merge, which groups show, and their priority. Nothing is
 * saved until OK, as in J2K.
 */
@Composable
internal fun EntryScanlatorDialog(
    scanlators: EntryScanlators,
    onSave: (ScanlatorEdit) -> Unit,
    onDismiss: () -> Unit,
) {
    var mergeMode by rememberSaveable { mutableStateOf(scanlators.mergeMode) }
    var hidden by rememberSaveable(stateSaver = NameSetSaver) { mutableStateOf(scanlators.hidden) }
    var priority by rememberSaveable(stateSaver = NameOrderSaver) { mutableStateOf<List<String>?>(null) }
    val order = priority?.takeIf { it.isNotEmpty() } ?: scanlators.order

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(ENTRY_SCANLATOR_DIALOG_TAG),
        title = { Text(stringResource(R.string.entry_scanlators)) },
        confirmButton = {
            TextButton(
                onClick = { onSave(ScanlatorEdit(mergeMode = mergeMode, priority = priority, hidden = hidden)) },
            ) {
                Text(stringResource(R.string.entry_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { priority = emptyList() }) {
                Text(stringResource(R.string.entry_scanlator_priority_reset))
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                SmartMergeMode.entries.forEach { mode ->
                    MergeModeRow(mode = mode, isSelected = mode == mergeMode, onClick = { mergeMode = mode })
                }

                order.forEachIndexed { index, name ->
                    ScanlatorRow(
                        name = name,
                        isShown = name !in hidden,
                        isFirst = index == 0,
                        onShownChange = { isShown -> hidden = if (isShown) hidden - name else hidden + name },
                        onMoveUp = { priority = order.movedUp(index) },
                    )
                }
            }
        },
    )
}

@Composable
private fun MergeModeRow(
    mode: SmartMergeMode,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val label =
        when (mode) {
            SmartMergeMode.FOLLOW_GLOBAL -> R.string.entry_merge_follow_global
            SmartMergeMode.ENABLED -> R.string.entry_merge_enabled
            SmartMergeMode.DISABLED -> R.string.entry_merge_disabled
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(text = stringResource(label), modifier = Modifier.padding(start = 16.dp))
    }
}

@Composable
private fun ScanlatorRow(
    name: String,
    isShown: Boolean,
    isFirst: Boolean,
    onShownChange: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = LocalTachiSpacing.current.rowHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                Modifier
                    .weight(1f)
                    .heightIn(min = LocalTachiSpacing.current.rowHeight)
                    .toggleable(value = isShown, onValueChange = onShownChange, role = Role.Checkbox),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = isShown, onCheckedChange = null)
            Text(text = name, modifier = Modifier.padding(start = 16.dp))
        }

        TachiIconButton(
            icon = Icons.Filled.KeyboardArrowUp,
            contentDescription = stringResource(R.string.entry_scanlator_move_up, name),
            onClick = onMoveUp,
            enabled = !isFirst,
        )
    }
}

private fun List<String>.movedUp(index: Int): List<String> = toMutableList().apply { add(index - 1, removeAt(index)) }

@Preview
@Composable
private fun EntryScanlatorDialogPreview() {
    TachiTheme(dynamicColor = false) {
        EntryScanlatorDialog(
            scanlators = EntryScanlators(order = listOf("Alpha", "Beta"), hidden = setOf("Beta")),
            onSave = {},
            onDismiss = {},
        )
    }
}
