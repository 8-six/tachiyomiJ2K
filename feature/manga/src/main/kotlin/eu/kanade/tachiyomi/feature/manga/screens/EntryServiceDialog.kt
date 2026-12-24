package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryServicePick
import eu.kanade.tachiyomi.feature.manga.state.EntryTrackingEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent

/** J2K's "Preferred service for details": the tracker asked first for this work, or the settings' order. */
@Composable
internal fun EntryServiceDialog(
    pick: EntryServicePick,
    onWorkEvent: (EntryWorkEvent) -> Unit,
) {
    val dismiss = { onWorkEvent(EntryTrackingEvent.PreferredServiceDismissed) }
    val choices = listOf(0 to stringResource(R.string.entry_preferred_default)) + pick.services.map { it.id to it.name }

    TachiAlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.entry_tracking_preferred)) },
        text = {
            Column {
                choices.forEach { (id, name) ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                                .selectable(selected = pick.selected == id, role = Role.RadioButton) {
                                    onWorkEvent(EntryTrackingEvent.PreferredServicePicked(id))
                                },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = pick.selected == id, onClick = null)
                        Text(name, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.entry_edit_cancel)) } },
    )
}
