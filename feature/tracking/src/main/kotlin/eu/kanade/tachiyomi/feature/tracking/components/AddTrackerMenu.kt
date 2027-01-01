package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

const val TRACKERS_ADD_TAG = "trackers_add"

/** The header's + of a work that has trackers already: the others it can be added to, each adding or logging in. */
@Suppress("UnstableCollections") // Both come from the sheet's state and change with it.
@Composable
internal fun AddTrackerMenu(
    offered: List<TrackerItem>,
    busy: Set<Int>,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = Icons.Filled.Add,
            contentDescription = stringResource(R.string.tracking_add_tracker),
            onClick = { isOpen = true },
            modifier = Modifier.testTag(TRACKERS_ADD_TAG),
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            offered.forEach { item ->
                TachiMenuItem(
                    text = { OfferedTracker(item) },
                    leadingIcon = {
                        TrackerLogo(syncId = item.syncId, size = TrackerLogoSize, isBusy = item.syncId in busy)
                    },
                    enabled = item.syncId !in busy,
                    onClick = {
                        isOpen = false
                        onEvent(item.addEvent)
                    },
                    modifier = Modifier.testTag(item.addTag),
                )
            }
        }
    }
}

// Only what the user has to do first is said: a tracker that is ready needs no second line.
@Composable
private fun OfferedTracker(item: TrackerItem) {
    Column {
        Text(text = item.name)

        if (!item.isLogged) {
            Text(
                text = stringResource(R.string.tracking_not_logged_in),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
