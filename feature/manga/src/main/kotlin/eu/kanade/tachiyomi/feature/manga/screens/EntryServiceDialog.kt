package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiRadioRow
import eu.kanade.tachiyomi.core.ui.components.TachiRowStyle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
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
                    TachiRadioRow(
                        isSelected = pick.selected == id,
                        onClick = { onWorkEvent(EntryTrackingEvent.PreferredServicePicked(id)) },
                        style = TachiRowStyle(gap = 12.dp, minHeight = LocalTachiSpacing.current.rowHeight),
                    ) {
                        Text(name)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TachiTextButton(onClick = dismiss) { Text(stringResource(R.string.entry_edit_cancel)) } },
    )
}
