package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuChoice
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseEvent
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseSort
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseSource
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseUiState
import android.R as AndroidR
import eu.kanade.tachiyomi.core.ui.R as UiR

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

    TachiSettingRow(
        supportingContent = { Text(text = supporting) },
        trailingContent = { TachiCheckbox(checked = isSelected) },
        modifier =
            modifier
                .fillMaxWidth()
                .toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onToggle() })
                .testTag("clear_database_source_${source.id}"),
        isOnCard = true,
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
                TachiMenuChoice(
                    label = stringResource(sort.labelRes()),
                    isSelected = state.sort == sort,
                    onClick = {
                        isExpanded = false
                        onEvent(ClearDatabaseEvent.Sort(sort))
                    },
                )
            }

            if (state.hasUninstalled) {
                TachiMenuDivider()
                TachiMenuAction(
                    label = stringResource(R.string.select_uninstalled_sources),
                    icon = painterResource(UiR.drawable.ic_select_all_24dp),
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
                TachiCheckRow(
                    isChecked = isKeepingRead,
                    onCheckedChange = { isChecked -> onEvent(ClearDatabaseEvent.KeepReadChanged(isChecked)) },
                    modifier = Modifier.testTag(CLEAR_DATABASE_KEEP_READ_TAG).padding(top = scaled(12.dp)),
                ) {
                    Text(
                        text = stringResource(R.string.clear_db_exclude_read),
                    )
                }
            }
        },
        confirmButton = {
            TachiDestructiveButton(
                onClick = { onEvent(ClearDatabaseEvent.ClearConfirmed) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(CLEAR_DATABASE_CONFIRM_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_clear))
            }
        },
        dismissButton = {
            TachiTextButton(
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
