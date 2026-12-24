package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.RemovedDownloads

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
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = TachiTokens.TouchTarget)
                            .toggleable(
                                value = isRemembered,
                                role = Role.Checkbox,
                                onValueChange = { checked -> isRemembered = checked },
                            ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = isRemembered, onCheckedChange = null)
                    Text(stringResource(R.string.entry_removed_remember))
                }
            }
        },
        confirmButton = { TextButton(onClick = { answer(true) }) { Text(stringResource(R.string.entry_delete)) } },
        dismissButton = {
            TextButton(onClick = { answer(false) }) { Text(stringResource(R.string.entry_removed_keep)) }
        },
    )
}
