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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryReread
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent

@Composable
internal fun ReadButton(
    target: EntryReadingTarget,
    actions: EntryActions,
    isExpanded: Boolean = true,
) {
    ReadAction(target = target, actions = actions) { label, onClick ->
        // As J2K, the floating button shows the chapter alone; what a tap does is still read out.
        val number = target.number?.takeIf { target.reread == EntryReread.NONE }
        val shown = number?.let { stringResource(R.string.entry_chapter_number, it) } ?: label

        ExtendedFloatingActionButton(
            expanded = isExpanded,
            onClick = onClick,
            icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
            text = { Text(shown, modifier = Modifier.clearAndSetSemantics {}) },
            modifier = Modifier.testTag(ENTRY_READ_BUTTON_TAG).semantics { contentDescription = label },
        )
    }
}

/** The read button of the header's own pane, which has room for it, so nothing floats over the chapters. */
@Composable
internal fun HeaderReadButton(
    target: EntryReadingTarget,
    actions: EntryActions,
    modifier: Modifier = Modifier,
) {
    ReadAction(target = target, actions = actions) { label, onClick ->
        TachiButton(text = label, onClick = onClick, modifier = modifier.testTag(ENTRY_READ_BUTTON_TAG))
    }
}

// J2K's button says "Start reading" before any progress, then names the chapter it continues.
@Composable
private fun ReadAction(
    target: EntryReadingTarget,
    actions: EntryActions,
    button: @Composable (label: String, onClick: () -> Unit) -> Unit,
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

    button(label) {
        when (target.reread) {
            EntryReread.NONE -> open()
            EntryReread.ASK -> isAsking = true
            EntryReread.RESET -> reset()
        }
    }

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
