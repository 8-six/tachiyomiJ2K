package eu.kanade.tachiyomi.feature.tracking.overlays

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.ReorderableToggleList
import eu.kanade.tachiyomi.feature.tracking.components.infoRes
import eu.kanade.tachiyomi.feature.tracking.components.orderLabels
import eu.kanade.tachiyomi.feature.tracking.components.titleRes
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.items
import eu.kanade.tachiyomi.core.ui.R as UiR

const val ORDERED_SELECTION_RESET_TAG = "ordered_selection_reset"

/** J2K's ordered selection sheet as a dialog: reorder and switch entries, then Save; Reset puts the defaults back. */
@Composable
internal fun OrderedSelectionDialog(
    order: TrackerDetailsOrder,
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    var picked by remember(order) { mutableStateOf(state.settings.items(order)) }
    val labels = orderLabels(order, state)

    TachiAlertDialog(
        onDismissRequest = { onEvent(TrackerDetailsEvent.DialogDismissed) },
        title = { Text(text = stringResource(order.titleRes())) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(order.infoRes()) + "\n\n" + stringResource(R.string.ordered_selection_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = scaled(8.dp)),
                )
                ReorderableToggleList(
                    items = picked,
                    labels = labels,
                    minEnabled = order.minEnabled,
                    onChange = { picked = it },
                )
            }
        },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(TrackerDetailsEvent.OrderSaved(order, picked)) },
                modifier = Modifier.testTag(TRACKER_DETAILS_SAVE_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_save))
            }
        },
        dismissButton = {
            Row {
                TachiTextButton(
                    onClick = { picked = state.settings.orderDefaults[order] ?: picked },
                    modifier = Modifier.testTag(ORDERED_SELECTION_RESET_TAG),
                ) {
                    Text(text = stringResource(UiR.string.ui_reset))
                }

                TachiTextButton(onClick = { onEvent(TrackerDetailsEvent.DialogDismissed) }) {
                    Text(text = stringResource(UiR.string.ui_cancel))
                }
            }
        },
    )
}
