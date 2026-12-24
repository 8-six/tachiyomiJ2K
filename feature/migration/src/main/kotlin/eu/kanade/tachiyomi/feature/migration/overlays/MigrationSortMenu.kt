package eu.kanade.tachiyomi.feature.migration.overlays

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.preferences.PreferenceValues.MigrationSourceOrder
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.migration.R

const val MIGRATION_SORT_TAG = "migration_sort_action"

/** J2K's `action_migration_sort` submenu: one checked order. */
@Composable
internal fun MigrationSortMenu(
    order: MigrationSourceOrder,
    onSelect: (MigrationSourceOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = ImageVector.vectorResource(R.drawable.ic_sort_24dp),
            contentDescription = stringResource(R.string.migration_sources_sort),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(MIGRATION_SORT_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            MigrationSourceOrder.entries.forEach { option ->
                TachiMenuItem(
                    text = { Text(stringResource(option.label())) },
                    trailingIcon =
                        if (option == order) {
                            { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                        } else {
                            null
                        },
                    onClick = {
                        isExpanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

private fun MigrationSourceOrder.label(): Int =
    when (this) {
        MigrationSourceOrder.Alphabetically -> R.string.migration_sort_alphabetically
        MigrationSourceOrder.MostEntries -> R.string.migration_sort_most_entries
        MigrationSourceOrder.Obsolete -> R.string.migration_sort_obsolete
    }
