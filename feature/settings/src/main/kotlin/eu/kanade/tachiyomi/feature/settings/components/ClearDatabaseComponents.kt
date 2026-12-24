package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseEvent
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseSort
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseSource
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseUiState
import android.R as AndroidR

const val CLEAR_DATABASE_CONFIRM_TAG = "clear_database_confirm"
const val CLEAR_DATABASE_KEEP_READ_TAG = "clear_database_keep_read"

/** One source: name, J2K's "%d non-library entries in database" and a checkbox; the whole row toggles. */
@Composable
internal fun ClearDatabaseSourceRow(
    source: ClearDatabaseSource,
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count =
        pluralStringResource(
            id = R.plurals.clear_database_source_item_count,
            count = source.works.toInt(),
            source.works,
        )
    val supporting =
        if (source.isInstalled) count else "$count · ${stringResource(R.string.clear_database_uninstalled)}"

    SettingsListItem(
        supportingContent = { Text(text = supporting) },
        trailingContent = { Checkbox(checked = isSelected, onCheckedChange = null) },
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onToggle() })
                .testTag("clear_database_source_${source.id}"),
    ) {
        Text(text = source.name)
    }
}

/** The overflow: J2K's sort group (alphabetical or most entries) and "Select uninstalled sources". */
@Composable
internal fun ClearDatabaseMenu(
    state: ClearDatabaseUiState,
    onEvent: (ClearDatabaseEvent) -> Unit,
    anchor: @Composable (onOpen: () -> Unit) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box {
        anchor { isExpanded = true }
        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            ClearDatabaseSort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(sort.labelRes())) },
                    leadingIcon = { RadioButton(selected = state.sort == sort, onClick = null) },
                    onClick = {
                        isExpanded = false
                        onEvent(ClearDatabaseEvent.Sort(sort))
                    },
                )
            }

            if (state.hasUninstalled) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.select_uninstalled_sources)) },
                    onClick = {
                        isExpanded = false
                        onEvent(ClearDatabaseEvent.SelectUninstalled)
                    },
                )
            }
        }
    }
}

/** J2K's confirmation, with "Keep entries with read chapters" ticked by default. */
@Composable
internal fun ClearDatabaseConfirmDialog(
    sourceCount: Int,
    isKeepingRead: Boolean,
    onEvent: (ClearDatabaseEvent) -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(ClearDatabaseEvent.ClearDismissed) },
        title = {
            Text(text = pluralStringResource(id = R.plurals.clear_database_title, count = sourceCount, sourceCount))
        },
        text = {
            Column {
                Text(text = stringResource(R.string.clear_database_confirmation))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .testTag(CLEAR_DATABASE_KEEP_READ_TAG)
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .heightIn(min = TachiTokens.TouchTarget)
                            .toggleable(
                                value = isKeepingRead,
                                role = Role.Checkbox,
                                onValueChange = { isChecked -> onEvent(ClearDatabaseEvent.KeepReadChanged(isChecked)) },
                            ),
                ) {
                    Checkbox(checked = isKeepingRead, onCheckedChange = null)
                    Text(
                        text = stringResource(R.string.clear_db_exclude_read),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onEvent(ClearDatabaseEvent.ClearConfirmed) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(CLEAR_DATABASE_CONFIRM_TAG),
            ) {
                Text(text = stringResource(R.string.clear))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onEvent(ClearDatabaseEvent.ClearDismissed) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget),
            ) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}

private fun ClearDatabaseSort.labelRes(): Int =
    when (this) {
        ClearDatabaseSort.ALPHABETICAL -> R.string.clear_database_sort_alphabetically
        ClearDatabaseSort.MOST_ENTRIES -> R.string.clear_database_sort_most_entries
    }
