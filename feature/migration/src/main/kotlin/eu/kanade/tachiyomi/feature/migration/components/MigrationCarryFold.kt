package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiFoldRow
import eu.kanade.tachiyomi.core.ui.components.TachiFoldRows
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiIndent
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationFlag

/** What the migration takes along, in one line that opens the boxes. Call it inside [TachiCardGroups]. */
@Composable
internal fun MigrationCarryFold(
    flags: MigrationFlags,
    onToggle: (MigrationFlag) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    TachiFoldRow(
        label = stringResource(R.string.migration_carry),
        summary = carrySummary(flags),
        isExpanded = isExpanded,
        onExpandedChange = { expanded -> isExpanded = expanded },
    )
    TachiFoldRows(isExpanded = isExpanded) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .tachiCard()
                    .tachiIndent()
                    .padding(LocalTachiSpacing.current.scaled(16.dp)),
        ) {
            MigrationFlagChips(flags = flags, onToggle = onToggle)
        }
    }
}

@Composable
private fun carrySummary(flags: MigrationFlags): String {
    val (taken, left) = MigrationFlag.entries.partition { flag -> flag.isOn(flags) }

    return when {
        left.isEmpty() -> stringResource(R.string.migration_carry_all)
        taken.isEmpty() -> stringResource(R.string.migration_carry_none)
        left.size < taken.size -> stringResource(R.string.migration_carry_except, flagNames(flags, isTaken = false))
        else -> stringResource(R.string.migration_carry_only, flagNames(flags, isTaken = true))
    }
}

@Composable
private fun flagNames(
    flags: MigrationFlags,
    isTaken: Boolean,
): String {
    val locale = textLocale
    val names =
        MigrationFlag.entries
            .filter { flag -> flag.isOn(flags) == isTaken }
            .map { flag -> stringResource(flag.labelRes()).lowercase(locale) }

    return names.joined(locale)
}
