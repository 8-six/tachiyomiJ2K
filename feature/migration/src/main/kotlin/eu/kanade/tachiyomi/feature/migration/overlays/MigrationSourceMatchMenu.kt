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
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceMatch

/** J2K's `pre_migration` menu. */
@Composable
internal fun MigrationSourceMatchMenu(
    onSelect: (MigrationSourceMatch) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.migration_pick_sources),
            onClick = { isExpanded = true },
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            MigrationSourceMatch.entries.forEach { match ->
                TachiMenuItem(
                    text = { Text(stringResource(match.label())) },
                    onClick = {
                        isExpanded = false
                        onSelect(match)
                    },
                )
            }
        }
    }
}

private fun MigrationSourceMatch.label(): Int =
    when (this) {
        MigrationSourceMatch.NONE -> R.string.migration_match_none
        MigrationSourceMatch.ALL -> R.string.migration_match_all
        MigrationSourceMatch.ENABLED -> R.string.migration_match_enabled
        MigrationSourceMatch.PINNED -> R.string.migration_match_pinned
    }
