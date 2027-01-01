package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_REMOVE_CONFIRM_TAG = "source_remove_confirm"
const val SOURCE_SAVE_NAME_TAG = "source_save_name"
const val SOURCE_SAVE_CONFIRM_TAG = "source_save_confirm"

/** J2K's "Remove from library" popup on a long press of a library work. */
@Composable
internal fun SourceRemoveDialog(
    item: CatalogItem,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.source_remove_title)) },
        text = { Text(text = item.title) },
        confirmButton = {
            TachiTextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag(SOURCE_REMOVE_CONFIRM_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_remove))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}

/** J2K's save search dialog: a name, and whether the search shows on every source. */
@Composable
internal fun SourceSaveSearchDialog(onEvent: (SourceEvent) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var isOnAllSources by rememberSaveable { mutableStateOf(false) }

    TachiAlertDialog(
        onDismissRequest = { onEvent(SourceEvent.SaveSearchDismissed) },
        title = { Text(text = stringResource(R.string.source_filter_save)) },
        text = {
            Column {
                TachiTextField(
                    value = name,
                    onValueChange = { text -> name = text },
                    label = { Text(text = stringResource(R.string.source_save_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag(SOURCE_SAVE_NAME_TAG),
                )
                TachiCheckRow(
                    isChecked = isOnAllSources,
                    onCheckedChange = { checked -> isOnAllSources = checked },
                ) {
                    Text(text = stringResource(R.string.source_save_all_sources))
                }
            }
        },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(SourceEvent.SearchSaved(name = name.trim(), isOnAllSources = isOnAllSources)) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag(SOURCE_SAVE_CONFIRM_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_save))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = { onEvent(SourceEvent.SaveSearchDismissed) }) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}
