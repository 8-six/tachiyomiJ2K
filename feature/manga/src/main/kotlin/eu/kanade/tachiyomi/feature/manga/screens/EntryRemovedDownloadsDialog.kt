package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.RemovedDownloads
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val NAMED = 5

/** J2K's "Chapters removed" dialog, which only its two buttons close. */
@Composable
internal fun EntryRemovedDownloadsDialog(
    removed: RemovedDownloads,
    onWorkEvent: (EntryWorkEvent) -> Unit,
) {
    var isRemembered by rememberSaveable { mutableStateOf(false) }
    val count = removed.titles.size
    val names =
        if (count > NAMED) {
            val more = count - NAMED + 1

            removed.titles.take(NAMED - 1).joinToString() + ", " +
                pluralStringResource(id = R.plurals.entry_removed_more, count = more, more)
        } else {
            removed.titles.joinToString()
        }

    val answer = { isDeleted: Boolean ->
        onWorkEvent(EntryWorkEvent.RemovedDownloadsAnswered(isDeleted = isDeleted, isRemembered = isRemembered))
    }

    TachiAlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.entry_removed_title)) },
        text = {
            Column {
                Text(pluralStringResource(id = R.plurals.entry_removed_downloads, count = count, count, names))
                TachiCheckRow(isChecked = isRemembered, onCheckedChange = { checked -> isRemembered = checked }) {
                    Text(stringResource(R.string.entry_removed_remember))
                }
            }
        },
        confirmButton = {
            TachiDestructiveButton(onClick = { answer(true) }) { Text(stringResource(UiR.string.ui_delete)) }
        },
        dismissButton = {
            TachiTextButton(onClick = { answer(false) }) { Text(stringResource(R.string.entry_removed_keep)) }
        },
    )
}
