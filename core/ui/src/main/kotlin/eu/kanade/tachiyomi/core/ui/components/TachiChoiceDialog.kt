package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import android.R as AndroidR

const val TACHI_CHOICE_TAG = "tachi_choice_"

/**
 * The pick of one of many [options] inside a sheet or a dialog, as J2K's single choice dialogs: a tap picks and
 * [onSelect] closes it. It starts at the [selected] one. Over a screen the choice opens [TachiChoiceSheet].
 */
@Suppress("UnstableCollections", "LongParameterList") // Its labels are built once per change of the row that opens it.
@Composable
fun TachiChoiceDialog(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = selected.coerceAtLeast(0))

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = title) },
        text = {
            LazyColumn(state = list, modifier = Modifier.selectableGroup()) {
                itemsIndexed(options) { index, option ->
                    TachiRadioRow(
                        isSelected = index == selected,
                        onClick = { onSelect(index) },
                        modifier = Modifier.testTag(TACHI_CHOICE_TAG + index),
                    ) {
                        Text(text = option)
                    }
                }
            }
        },
        confirmButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(AndroidR.string.cancel)) }
        },
    )
}
