package eu.kanade.tachiyomi.feature.tracking.overlays

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.KeyboardType
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACKING_CHAPTERS_FIELD_TAG = "tracking_chapters_field"
const val TRACKING_DIALOG_CONFIRM_TAG = "tracking_dialog_confirm"

/** J2K's chapter picker, from 0 to the tracker's total when it knows one. */
@Composable
internal fun ChaptersDialog(
    current: Int,
    total: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(current.toString()) }
    val value = text.toIntOrNull()
    val isValid = value != null && value >= 0 && (total <= 0 || value <= total)

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.tracking_chapters)) },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TachiIconButton(
                    icon = ImageVector.vectorResource(R.drawable.ic_remove_24dp),
                    contentDescription = stringResource(R.string.tracking_chapter_less),
                    onClick = { text = ((value ?: 0) - 1).coerceAtLeast(0).toString() },
                )
                TachiTextField(
                    value = text,
                    onValueChange = { input -> text = input.filter { char -> char.isDigit() } },
                    singleLine = true,
                    isError = !isValid,
                    suffix = { if (total > 0) Text(text = "/ $total") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag(TRACKING_CHAPTERS_FIELD_TAG),
                )
                TachiIconButton(
                    icon = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.tracking_chapter_more),
                    onClick = {
                        val next = (value ?: 0) + 1

                        text = (if (total > 0) next.coerceAtMost(total) else next).toString()
                    },
                )
            }
        },
        confirmButton = {
            TachiTextButton(
                onClick = { if (value != null) onPick(value) },
                enabled = isValid,
                modifier = Modifier.testTag(TRACKING_DIALOG_CONFIRM_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_ok))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}
