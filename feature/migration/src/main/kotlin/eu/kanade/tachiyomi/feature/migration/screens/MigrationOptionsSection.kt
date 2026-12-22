package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationFlag
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptions
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceRow
import eu.kanade.tachiyomi.feature.migration.state.isSelected

/** J2K's "Data to include in migration" boxes, as chips. */
@Composable
internal fun MigrationFlagChips(
    flags: MigrationFlags,
    onToggle: (MigrationFlag) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(R.string.migration_flags_heading))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (flag in MigrationFlag.entries) {
                TachiFilterChip(
                    label = stringResource(flag.labelRes()),
                    selected = flag.isOn(flags),
                    onClick = { onToggle(flag) },
                )
            }
        }
    }
}

/** J2K's source list: picked sources come first, in search order. */
@Composable
internal fun MigrationSourceChips(
    options: MigrationOptions,
    onToggle: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(R.string.migration_sources_heading))
        Text(
            text = stringResource(R.string.migration_sources_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (source in options.orderedSources) {
                TachiFilterChip(
                    label = source.label(),
                    selected = options.isSelected(source.id),
                    onClick = { onToggle(source.id) },
                )
            }
        }
    }
}

private fun MigrationSourceRow.label(): String = if (language.isBlank()) name else "$name (${language.uppercase()})"

private fun MigrationFlag.labelRes(): Int =
    when (this) {
        MigrationFlag.CHAPTERS -> R.string.migration_flag_chapters
        MigrationFlag.HISTORY -> R.string.migration_flag_history
        MigrationFlag.CATEGORIES -> R.string.migration_flag_categories
        MigrationFlag.TRACKING -> R.string.migration_flag_tracking
        MigrationFlag.CUSTOM_INFO -> R.string.migration_flag_custom_info
        MigrationFlag.DOWNLOADS -> R.string.migration_flag_downloads
    }
