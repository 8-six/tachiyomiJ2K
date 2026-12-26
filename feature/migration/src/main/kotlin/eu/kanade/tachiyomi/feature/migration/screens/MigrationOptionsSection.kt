package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationFlag

/** J2K's "Data to include in migration" boxes, as chips. */
@Composable
internal fun MigrationFlagChips(
    flags: MigrationFlags,
    onToggle: (MigrationFlag) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(4.dp))) {
        TachiHeadingText(stringResource(R.string.migration_flags_heading))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp)),
            verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp)),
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

private fun MigrationFlag.labelRes(): Int =
    when (this) {
        MigrationFlag.CHAPTERS -> R.string.migration_flag_chapters
        MigrationFlag.HISTORY -> R.string.migration_flag_history
        MigrationFlag.CATEGORIES -> R.string.migration_flag_categories
        MigrationFlag.TRACKING -> R.string.migration_flag_tracking
        MigrationFlag.CUSTOM_INFO -> R.string.migration_flag_custom_info
        MigrationFlag.DOWNLOADS -> R.string.migration_flag_downloads
    }
