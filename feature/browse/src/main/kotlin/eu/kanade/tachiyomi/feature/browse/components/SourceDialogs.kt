package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryPick
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent

const val SOURCE_REMOVE_CONFIRM_TAG = "source_remove_confirm"
const val SOURCE_SAVE_NAME_TAG = "source_save_name"
const val SOURCE_SAVE_CONFIRM_TAG = "source_save_confirm"
const val SOURCE_CATEGORIES_CONFIRM_TAG = "source_categories_confirm"

private val CheckGap = 8.dp

/** J2K's "Remove from library" popup on a long press of a library work. */
@Composable
internal fun SourceRemoveDialog(
    item: CatalogItem,
    onEvent: (SourceEvent) -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(SourceEvent.RemovalDismissed) },
        title = { Text(text = stringResource(R.string.source_remove_title)) },
        text = { Text(text = item.title) },
        confirmButton = {
            TextButton(
                onClick = { onEvent(SourceEvent.RemovalConfirmed) },
                modifier = Modifier.testTag(SOURCE_REMOVE_CONFIRM_TAG),
            ) {
                Text(text = stringResource(R.string.source_remove))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(SourceEvent.RemovalDismissed) }) {
                Text(text = stringResource(R.string.source_cancel))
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
                OutlinedTextField(
                    value = name,
                    onValueChange = { text -> name = text },
                    label = { Text(text = stringResource(R.string.source_save_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag(SOURCE_SAVE_NAME_TAG),
                )
                CheckRow(
                    label = stringResource(R.string.source_save_all_sources),
                    isChecked = isOnAllSources,
                    onChange = { checked -> isOnAllSources = checked },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onEvent(SourceEvent.SearchSaved(name = name.trim(), isOnAllSources = isOnAllSources)) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag(SOURCE_SAVE_CONFIRM_TAG),
            ) {
                Text(text = stringResource(R.string.source_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(SourceEvent.SaveSearchDismissed) }) {
                Text(text = stringResource(R.string.source_cancel))
            }
        },
    )
}

/** The categories a new library work goes to, when the default category is "always ask". */
@Composable
internal fun SourceCategoryDialog(
    pick: SourceCategoryPick,
    onEvent: (SourceEvent) -> Unit,
) {
    var picked by rememberSaveable { mutableStateOf(emptyList<String>()) }

    TachiAlertDialog(
        onDismissRequest = { onEvent(SourceEvent.CategoryPickDismissed) },
        title = { Text(text = stringResource(R.string.source_categories_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                pick.names.forEach { name ->
                    CheckRow(
                        label = name,
                        isChecked = name in picked,
                        onChange = { checked -> picked = if (checked) picked + name else picked - name },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onEvent(SourceEvent.CategoriesPicked(picked.toSet())) },
                modifier = Modifier.testTag(SOURCE_CATEGORIES_CONFIRM_TAG),
            ) {
                Text(text = stringResource(R.string.source_categories_add))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(SourceEvent.CategoryPickDismissed) }) {
                Text(text = stringResource(R.string.source_cancel))
            }
        },
    )
}

@Composable
private fun CheckRow(
    label: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .toggleable(value = isChecked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CheckGap),
    ) {
        Checkbox(checked = isChecked, onCheckedChange = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
