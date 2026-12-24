package eu.kanade.tachiyomi.feature.tracking.overlays

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiRadioRow
import eu.kanade.tachiyomi.core.ui.components.TachiRowStyle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.tracking.R

const val TRACKING_CHOICE_TAG = "tracking_choice_"

/** J2K's single choice pickers of the status and the score. */
@Suppress("UnstableCollections") // The labels are built by the dialog that opens this one, once per opening.
@Composable
internal fun ChoiceDialog(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            LazyColumn(state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex.coerceAtLeast(0))) {
                itemsIndexed(options) { index, option ->
                    TachiRadioRow(
                        isSelected = index == selectedIndex,
                        onClick = { onPick(index) },
                        modifier = Modifier.testTag(TRACKING_CHOICE_TAG + index),
                        style = TachiRowStyle(gap = 12.dp),
                    ) {
                        Text(text = option, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.tracking_cancel))
            }
        },
    )
}
