package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * J2K's "Reset chapter?" dialog, from a long press on a chapter of the History. The box widens it to every chapter of
 * the series, and [onConfirm] receives whether it was ticked.
 */
@Composable
internal fun HistoryResetDialog(
    chapterTitle: String,
    onConfirm: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isWholeSeries by rememberSaveable { mutableStateOf(false) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.recents_reset_chapter_question)) },
        text = {
            Column {
                Text(text = stringResource(R.string.recents_reset_chapter_message, chapterTitle))
                TachiCheckRow(isChecked = isWholeSeries, onCheckedChange = { checked -> isWholeSeries = checked }) {
                    Text(
                        text = stringResource(R.string.recents_reset_all_for_series),
                    )
                }
            }
        },
        confirmButton = {
            TachiDestructiveButton(onClick = { onConfirm(isWholeSeries) }) {
                Text(text = stringResource(UiR.string.ui_reset))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(UiR.string.ui_cancel)) }
        },
    )
}
