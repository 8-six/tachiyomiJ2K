package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryReread
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent

// J2K's button says "Start reading" before any progress, then names the chapter it continues.
@Composable
internal fun ReadButton(
    target: EntryReadingTarget,
    actions: EntryActions,
    isExpanded: Boolean = true,
) {
    var isAsking by remember { mutableStateOf(false) }
    val open = { actions.onChapterClick(target.chapterPath) }
    val reset = { actions.onWorkEvent(EntryWorkEvent.RereadStarted(then = open)) }

    val label =
        when {
            target.reread != EntryReread.NONE -> stringResource(R.string.entry_read_again)
            target.isFirst -> stringResource(R.string.entry_start_reading)
            target.number == null -> stringResource(R.string.entry_continue_reading)
            target.isResume -> stringResource(R.string.entry_continue_chapter, target.number)
            else -> stringResource(R.string.entry_read_chapter, target.number)
        }

    ExtendedFloatingActionButton(
        expanded = isExpanded,
        onClick = {
            when (target.reread) {
                EntryReread.NONE -> open()
                EntryReread.ASK -> isAsking = true
                EntryReread.RESET -> reset()
            }
        },
        // Shrunk on a scroll down, the icon alone still names the action.
        icon = { Icon(Icons.Filled.PlayArrow, contentDescription = label.takeUnless { isExpanded }) },
        text = { Text(label) },
        modifier = Modifier.testTag(ENTRY_READ_BUTTON_TAG),
    )

    if (isAsking) {
        RereadDialog(
            onReset = {
                isAsking = false
                reset()
            },
            onKeep = {
                isAsking = false
                open()
            },
            onDismiss = { isAsking = false },
        )
    }
}

// J2K asks before it marks a finished work unread; "No" opens the first chapter and keeps the read marks.
@Composable
private fun RereadDialog(
    onReset: () -> Unit,
    onKeep: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.entry_reread_title)) },
        text = { Text(stringResource(R.string.entry_reread_message)) },
        confirmButton = { TextButton(onClick = onReset) { Text(stringResource(R.string.entry_reread_reset)) } },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(R.string.entry_reread_keep)) } },
    )
}
