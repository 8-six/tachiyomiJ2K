package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceSheet
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryServicePick
import eu.kanade.tachiyomi.feature.manga.state.EntryTrackingEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent

/** J2K's "Preferred service for details": the tracker asked first for this work, or the settings' order. */
@Composable
internal fun EntryServiceSheet(
    pick: EntryServicePick,
    onWorkEvent: (EntryWorkEvent) -> Unit,
) {
    val choices = listOf(0 to stringResource(R.string.entry_preferred_default)) + pick.services.map { it.id to it.name }

    TachiChoiceSheet(
        title = stringResource(R.string.entry_tracking_preferred),
        options = choices.map { (_, name) -> name },
        selected = choices.indexOfFirst { (id, _) -> id == pick.selected },
        onSelect = { index -> onWorkEvent(EntryTrackingEvent.PreferredServicePicked(choices[index].first)) },
        onDismiss = { onWorkEvent(EntryTrackingEvent.PreferredServiceDismissed) },
    )
}
