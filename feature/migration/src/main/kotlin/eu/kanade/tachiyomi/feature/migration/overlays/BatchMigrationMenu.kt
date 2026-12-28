package eu.kanade.tachiyomi.feature.migration.overlays

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/** The list's own menu: the search options, which start the search again. */
@Composable
internal fun BatchMigrationMenu(
    onOptionsOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isExpanded = true },
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            TachiMenuItem(
                text = { Text(stringResource(R.string.migration_batch_options)) },
                onClick = {
                    isExpanded = false
                    onOptionsOpen()
                },
            )
        }
    }
}
